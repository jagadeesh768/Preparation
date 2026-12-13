package com.example.demo.service;

import com.example.demo.api.DeviceRecord;
import com.example.demo.data.DeviceDocument;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

@Service
public class DeviceCatalogService {
    private final MongoTemplate mongoTemplate;

    public DeviceCatalogService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public List<DeviceRecord> findDevices(String queryText) {
        Query query = new Query().with(Sort.by(Sort.Direction.ASC, "name")).limit(100);
        if (queryText != null && !queryText.isBlank()) {
            String pattern = Pattern.quote(queryText.trim());
            query.addCriteria(new Criteria().orOperator(
                    Criteria.where("name").regex(pattern, "i"),
                    Criteria.where("category").regex(pattern, "i"),
                    Criteria.where("manufacturer").regex(pattern, "i"),
                    Criteria.where("model").regex(pattern, "i")
            ));
        }

        return mongoTemplate.find(query, DeviceDocument.class)
                .stream()
                .map(device -> new DeviceRecord(
                        device.slug(),
                        device.name(),
                        device.category(),
                        device.manufacturer(),
                        device.model(),
                        device.summary(),
                        device.manualUrl()
                ))
                .toList();
    }
}
