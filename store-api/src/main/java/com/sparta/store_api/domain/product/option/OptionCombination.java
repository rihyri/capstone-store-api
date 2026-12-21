package com.sparta.store_api.domain.product.option;

import java.util.Map;

public record OptionCombination(String optionKey, Map<String, String> optionValues, int stock) {
}
