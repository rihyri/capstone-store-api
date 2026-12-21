package com.sparta.store_api.domain.product.option;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sparta.store_api.domain.product.entity.Sku;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OptionParserTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    // 실제 요청처럼 JSON 문자열 → Map (LinkedHashMap 이라 순서 유지)
    private Map<String, Object> json(String json) throws Exception {
        return objectMapper.readValue(json, new TypeReference<>() {
        });
    }

    @Test
    @DisplayName("기획안 예시 옵션 JSON → 마지막 단계 조합마다 SKU 하나")
    void planExample() throws Exception {

        List<OptionCombination> result = OptionParser.parse(json("""
            {"색상": {"네이비": {"사이즈": {"M": 10, "L": 5}}, "블랙": {"사이즈": {"M": 20}}}}
            """), null);

        assertThat(result).extracting(OptionCombination::optionKey)
            .containsExactly("색상:네이비|사이즈:M", "색상:네이비|사이즈:L", "색상:블랙|사이즈:M");
        assertThat(result).extracting(OptionCombination::stock).containsExactly(10, 5, 20);
        assertThat(result.get(0).optionValues()).isEqualTo(Map.of("색상", "네이비", "사이즈", "M"));
    }

    @Test
    @DisplayName("가지마다 깊이가 달라도 된다.")
    void uneventDepth() throws Exception {

        List<OptionCombination> result = OptionParser.parse(json("""
            {"색상": {"화이트": 3, "블랙": {"사이즈": {"M": 1}}}}
            """), null);

        assertThat(result).extracting(OptionCombination::optionKey)
            .containsExactly("색상:화이트", "색상:블랙|사이즈:M");
    }

    @Test
    @DisplayName("옵션이 없으면 stock 으로 DEFAULT SKU 하나")
    void noOption() {
        assertThat(OptionParser.parse(null, 7))
            .singleElement()
            .satisfies(c -> {
                assertThat(c.optionKey()).isEqualTo(Sku.DEFAULT_OPTION_KEYS);
                assertThat(c.stock()).isEqualTo(7);
            });
        assertThat(OptionParser.parse(Map.of(), 7)).hasSize(1);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
        "{\"색상\": {\"네이비\": 10}, \"사이즈\": {\"M\": 5}}",
        "{\"색상\": {}}",
        "{\"색상\": [\"네이비\"]}",
        "{\"색상\": {\"네이비\": {}}}",
        "{\"색상\": {\"네이비\": 10.5}}",
        "{\"색상\": {\"네이비\": -1}}",
        "{\"색상\": {\"네이비\": \"10\"}}",
        "{\"색상\": {\"네이:비\": 10}}",
        "{\"색상\": {\"네이비\": {\"색상\": {\"M\": 1}}}}",
        "{\"사이즈\": {\"M\": 1, \" M\": 2}}"
    })
    @DisplayName("형식 위반 → INVALID_PRODUCT_OPTION")
    void invalidOptions(String raw) throws Exception {
        Map<String, Object> options = json(raw);

        assertInvalid(options, null);
    }

    @Test
    @DisplayName("옵션과 stock을 함께 보내거나, 둘 다 없으면 거부")
    void stockMismatch() throws Exception {
        assertInvalid(json("{\"색상\": {\"네이비\": 10}}"), 5);
        assertInvalid(null, null);
    }

    private void assertInvalid(Map<String, Object> options, Integer stock) {
        assertThatThrownBy(() -> OptionParser.parse(options, stock))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(ErrorCode.INVALID_PRODUCT_OPTION);
    }
}