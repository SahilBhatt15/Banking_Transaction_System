package com.banking.transaction.web;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.io.IOException;
import java.math.BigDecimal;

/**
 * Money is sent to the browser as an exact decimal string such as
 * "10000.00", never as a JSON number, which JavaScript would turn into
 * a binary floating-point value.
 */
@Configuration
@Profile("ui")
public class JsonConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer exactDecimals() {
        return builder -> builder.serializerByType(BigDecimal.class,
                new StdSerializer<>(BigDecimal.class) {
                    @Override
                    public void serialize(BigDecimal value,
                                          JsonGenerator generator,
                                          SerializerProvider provider)
                            throws IOException {
                        generator.writeString(value.toPlainString());
                    }
                });
    }
}
