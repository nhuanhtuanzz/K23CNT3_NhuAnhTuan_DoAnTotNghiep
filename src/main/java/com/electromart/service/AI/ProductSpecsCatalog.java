
package com.electromart.service.AI;

import com.electromart.entity.SanPham;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Component
public class ProductSpecsCatalog {

    private static final Logger log =
            LoggerFactory.getLogger(ProductSpecsCatalog.class);

    private record Entry(
            List<String> keys,
            String facts,
            int batteryMah,
            int chargingWatt,
            int batteryPlaybackHours,
            String source
    ) {}

    private final List<Entry> entries;
    private final String generalKnowledge;

    public ProductSpecsCatalog(ObjectMapper objectMapper) {
        List<Entry> loaded = new ArrayList<>();
        String guide = "";

        try {
            JsonNode root = objectMapper.readTree(
                    new ClassPathResource("ai/product-specs.json").getInputStream()
            );

            JsonNode guideNode = root.path("generalKnowledge");

            if (guideNode.isArray()) {
                List<String> lines = new ArrayList<>();
                guideNode.forEach(item -> lines.add(item.asString()));
                guide = String.join("\n", lines);
            }

            JsonNode products = root.path("products");

            if (products.isArray()) {
                for (JsonNode product : products) {
                    List<String> keys = new ArrayList<>();

                    product.path("keys").forEach(
                            key -> keys.add(normalize(key.asString()))
                    );

                    String facts = product.path("facts").asString("");

                    if (!keys.isEmpty() && !facts.isBlank()) {
                        loaded.add(new Entry(
                                keys,
                                facts,
                                product.path("batteryMah").asInt(0),
                                product.path("chargingWatt").asInt(0),
                                product.path("batteryPlaybackHours").asInt(0),
                                product.path("source").asString("")
                        ));
                    }
                }
            }

        } catch (IOException | RuntimeException e) {
            log.error(
                    "Không tải được kho thông số sản phẩm bổ sung: {}",
                    e.getMessage()
            );
        }

        this.entries = loaded.stream()
                .sorted(Comparator.comparingInt(
                        (Entry entry) -> entry.keys().stream()
                                .mapToInt(String::length)
                                .max()
                                .orElse(0)
                ).reversed())
                .toList();

        this.generalKnowledge = guide;

        log.info(
                "Đã nạp {} nhóm thông số sản phẩm bổ sung.",
                entries.size()
        );
    }

    public String factsFor(SanPham product) {
        Entry entry = findEntry(product);
        return entry == null ? "" : entry.facts();
    }

    public int batteryMahFor(SanPham product) {
        Entry entry = findEntry(product);
        return entry == null ? 0 : entry.batteryMah();
    }

    public int chargingWattFor(SanPham product) {
        Entry entry = findEntry(product);
        return entry == null ? 0 : entry.chargingWatt();
    }

    public int batteryPlaybackHoursFor(SanPham product) {
        Entry entry = findEntry(product);
        return entry == null ? 0 : entry.batteryPlaybackHours();
    }

    public String generalKnowledge() {
        return generalKnowledge;
    }

    public String sourceFor(SanPham product) {
        Entry entry = findEntry(product);
        return entry == null ? "" : entry.source();
    }

    private Entry findEntry(SanPham product) {
        if (product == null) return null;

        String name = normalize(product.getTenSanPham());

        if (name.isBlank()) return null;

        return entries.stream()
                .filter(entry -> entry.keys().stream()
                        .anyMatch(name::contains))
                .findFirst()
                .orElse(null);
    }

    private static String normalize(String value) {
        if (value == null) return "";

        return Normalizer.normalize(
                        value.toLowerCase(Locale.ROOT),
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}", "")
                .replace('đ', 'd')
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
    }
}
