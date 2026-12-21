package com.sparta.store_api.domain.product.option;

import com.sparta.store_api.domain.product.entity.Sku;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// {"색상": {...}} → {"네이비": ..., "블랙" ....}, 끝 값은 재고 (정수)
public class OptionParser {

    private static final int MAX_DEPTH = 5;
    private static final int MAX_COMBINATIONS = 100;
    private static final int MAX_KEY_LENGTH = 255;

    private OptionParser () {}

    public static List<OptionCombination> parse(Map<String, Object> options, Integer stock) {

        if (options == null || options.isEmpty()) {
            if (stock == null) {
                throw invalid("옵션이 없는 상품은 재고(stock)가 필요합니다.");
            }

            return List.of(new OptionCombination(Sku.DEFAULT_OPTION_KEYS, Map.of(), toStock(stock)));
        }

        if (stock != null) {
            throw invalid("옵션이 있는 상품의 재고는 옵션 JSON의 마지막 값으로 입력합니다.");
        }

        List<OptionCombination> result = new ArrayList<>();
        parseNameLevel(options, new LinkedHashMap<>(), result, new HashSet<>(), 1);
        return result;
    }

    // {"색상": {...}} : 옵션 이름 단계, 키는 정확히 1개
    private static void parseNameLevel(Map<?,?> node, LinkedHashMap<String, String> path, List<OptionCombination> result, Set<String> keys, int depth) {

        if (depth > MAX_DEPTH) {
            throw invalid("옵션 단계는 최대 %d개입니다.".formatted(MAX_DEPTH));
        }

        if (node.size() != 1) {
            throw invalid("옵션 이름 단계에는 이름이 하나만 와야 합니다.");
        }

        Map.Entry<?,?> entry = node.entrySet().iterator().next();
        String name = toKey(entry.getKey());

        if (path.containsKey(name)) {
            throw invalid("한 조합에 같은 옵션 이름이 두 번 나올 수 없습니다. :" + name);
        }

        if (!(entry.getValue() instanceof Map<?,?> values) || values.isEmpty()) {
            throw invalid("옵션 '%s' 의 값 목록은 비어 있지 않은 객체여야 합니다.".formatted(name));
        }

        for (Map.Entry<?, ?> valueEntry : values.entrySet()) {
            LinkedHashMap<String, String> nextPath = new LinkedHashMap<>(path);
            nextPath.put(name, toKey(valueEntry.getKey()));

            Object child = valueEntry.getValue();

            if (child instanceof Map<?, ?> childMap) {
                parseNameLevel(childMap, nextPath, result, keys, depth + 1);
            } else {
                addCombination(nextPath, child, result, keys);
            }
        }
    }

    private static void addCombination(LinkedHashMap<String, String> path, Object rawStock, List<OptionCombination> result, Set<String> keys) {

        String optionKey = path.entrySet().stream()
            .map(e -> e.getKey() + ":" + e.getValue())
            .collect(Collectors.joining("|"));

        if (optionKey.length() > MAX_KEY_LENGTH) {
            throw invalid("옵션 조합이 너무 깁니다 : " + optionKey);
        }

         if (!keys.add(optionKey)) {
             throw invalid("중복된 옵션 조합입니다 :" + optionKey);
         }

         if (result.size() >= MAX_COMBINATIONS) {
             throw invalid("옵션 조합은 최대 %d개 입니다.".formatted(MAX_COMBINATIONS));
         }

         result.add(new OptionCombination(optionKey, path, toStock(rawStock)));
    }

    private static String toKey(Object rawKey) {

        String key = String.valueOf(rawKey).trim();

        if (key.isEmpty()) {
            throw invalid("옵션 이름과 값은 비어 있을 수 없습니다.");
        }

        if (key.contains(":") || key.contains("|")) {
            throw invalid("옵션 이름과 값에는 ':' 와 '|'를 쓸 수 없습니다. :" + key);
        }

        return key;
    }

    private static int toStock(Object rawStock) {

        if (!(rawStock instanceof Integer || rawStock instanceof Long)) {
            throw invalid("재고는 0 이상의 정수여야 합니다. :" + rawStock);
        }

        long stock = ((Number) rawStock).longValue();

        if (stock < 0 || stock > Integer.MAX_VALUE) {
            throw invalid("재고는 0 이사으이 정수여야 합니다. :" + rawStock);
        }

        return (int) stock;
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.INVALID_PRODUCT_OPTION, message);
    }
}
