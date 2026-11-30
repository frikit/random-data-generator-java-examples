/*
 * Copyright (c) 2026 random-data-generator contributors
 *
 * Licensed under the MIT License. See LICENSE in the project root for license information.
 */
package io.github.frikit.rdg.examples.contracts;

import com.networknt.schema.Error;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SchemaRegistryConfig;
import com.networknt.schema.SpecificationVersion;
import io.github.frikit.rdg.generator.GeneratorConfig;
import io.github.frikit.rdg.generator.schema.Schema;
import io.github.frikit.rdg.generator.schema.SchemaParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * One of the API's contracts: a hand-written JSON Schema file under {@code src/test/resources/contracts}, read twice.
 * random-data-generator reads it to generate payloads, and a JSON Schema validator reads it to judge them.
 */
final class Contract {

    static final JsonMapper JSON = JsonMapper.builder().build();

    static final Contract CUSTOMER = load("customer");
    static final Contract ORDER = load("order");

    private final String name;
    private final String text;
    private final com.networknt.schema.Schema validator;

    private Contract(String name, String text, boolean formatAssertions) {
        this.name = name;
        this.text = text;
        // In Draft 2020-12 "format" is only an annotation unless the validator is told to assert it.
        this.validator = SchemaRegistry.withDefaultDialect(
                        SpecificationVersion.DRAFT_2020_12,
                        builder -> builder.schemaRegistryConfig(SchemaRegistryConfig.builder()
                                .formatAssertionsEnabled(formatAssertions)
                                .build()))
                .getSchema(JSON.readTree(text));
    }

    static Contract load(String name) {
        String resource = "/contracts/" + name + ".schema.json";
        try (InputStream in =
                Objects.requireNonNull(Contract.class.getResourceAsStream(resource), () -> "no contract " + resource)) {
            return new Contract(name, new String(in.readAllBytes(), StandardCharsets.UTF_8), true);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The same contract judged by a validator that treats {@code format} as an annotation only. */
    Contract withoutFormatAssertions() {
        return new Contract(name, text, false);
    }

    String name() {
        return name;
    }

    /** A random-data-generator schema of the contract: a generator of records that the contract describes. */
    Schema generator(GeneratorConfig config) {
        Map<String, Object> document = JSON.readValue(text, new TypeReference<Map<String, Object>>() {});
        return SchemaParser.fromJsonSchema(document, config);
    }

    /** {@code count} payloads of the contract, written as JSON lines by the schema and read back as JSON. */
    List<JsonNode> payloads(GeneratorConfig config, int count) {
        return generator(config)
                .toJsonLines(count)
                .lines()
                .filter(line -> !line.isBlank())
                .map(JSON::readTree)
                .collect(Collectors.toList());
    }

    /** The validator's errors for a payload; none for a payload the contract accepts. */
    List<Error> validate(JsonNode payload) {
        return validator.validate(payload);
    }

    @Override
    public String toString() {
        return name;
    }
}
