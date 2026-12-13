package com.example.demo.config;

import com.example.demo.data.DeviceDocument;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "app.catalog.seed-defaults",
        havingValue = "true",
        matchIfMissing = true
)
public class CatalogDataInitializer implements ApplicationRunner {
    private final MongoTemplate mongoTemplate;

    public CatalogDataInitializer(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (mongoTemplate.count(new Query(), DeviceDocument.class) == 0) {
            mongoTemplate.insertAll(defaultDevices());
        }

        mongoTemplate.indexOps("instrument_conversation_history").ensureIndex(
                new Index()
                        .on("conversationId", Sort.Direction.ASC)
                        .on("createdAt", Sort.Direction.ASC)
        );
    }

    private static List<DeviceDocument> defaultDevices() {
        return List.of(
                new DeviceDocument("oscilloscope", "Oscilloscope", "Measurement",
                        null, null, null, null),
                new DeviceDocument("function-generator", "Function Generator",
                        "Signal Generation", null, null, null, null),
                new DeviceDocument("megger", "Megger", "Insulation Testing",
                        null, null, null, null),
                new DeviceDocument("spectrum-analyzer", "Spectrum Analyzer",
                        "RF Measurement", null, null, null, null),
                new DeviceDocument("digital-multimeter", "Digital Multimeter",
                        "Measurement", null, null, null, null),
                new DeviceDocument("plc", "PLC", "Industrial Automation",
                        null, null, null, null),
                new DeviceDocument("bench-power-supply", "Bench Power Supply",
                        "Power", null, null, null, null)
        );
    }
}
