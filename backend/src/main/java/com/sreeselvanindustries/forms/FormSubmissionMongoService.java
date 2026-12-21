package com.sreeselvanindustries.forms;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

@Service
public class FormSubmissionMongoService {

    public static final String COLLECTION_NAME = "form";

    private static final Logger log = LoggerFactory.getLogger(FormSubmissionMongoService.class);

    private final ObjectProvider<MongoTemplate> mongoTemplateProvider;
    private final String mongoUri;

    public FormSubmissionMongoService(
            ObjectProvider<MongoTemplate> mongoTemplateProvider,
            @Value("${spring.data.mongodb.uri:mongodb://localhost:27017/steal}") String mongoUri
    ) {
        this.mongoTemplateProvider = mongoTemplateProvider;
        this.mongoUri = mongoUri;
    }

    public void record(FormSubmissionDocument document) {
        MongoTemplate mongoTemplate = mongoTemplateProvider.getIfAvailable();
        if (mongoTemplate == null) {
            return;
        }
        if (document.getSubmittedAt() == null) {
            document.setSubmittedAt(Instant.now());
        }
        try {
            mongoTemplate.save(document, COLLECTION_NAME);
        } catch (Exception ex) {
            log.warn("Failed to persist form submission to MongoDB ({}/{}): {}",
                    mongoUri, COLLECTION_NAME, ex.getMessage());
        }
    }

    public List<FormSubmissionDocument> listRecent(String category, int limit) {
        MongoTemplate mongoTemplate = mongoTemplateProvider.getIfAvailable();
        if (mongoTemplate == null) {
            return List.of();
        }
        int boundedLimit = Math.min(Math.max(limit, 1), 500);
        Query query = new Query()
                .with(Sort.by(Sort.Direction.DESC, "submittedAt"))
                .limit(boundedLimit);
        if (category != null && !category.isBlank()) {
            query.addCriteria(Criteria.where("category").is(category.trim().toUpperCase(Locale.ROOT)));
        }
        try {
            return mongoTemplate.find(query, FormSubmissionDocument.class, COLLECTION_NAME);
        } catch (Exception ex) {
            log.warn("Failed to query MongoDB ({}/{}): {}", mongoUri, COLLECTION_NAME, ex.getMessage());
            return List.of();
        }
    }

    public List<FormSubmissionDocument> listAccountSeeds() {
        MongoTemplate mongoTemplate = mongoTemplateProvider.getIfAvailable();
        if (mongoTemplate == null) {
            return List.of();
        }
        Query query = new Query(Criteria.where("passwordHash").ne(null))
                .with(Sort.by(Sort.Direction.ASC, "submittedAt"));
        try {
            return mongoTemplate.find(query, FormSubmissionDocument.class, COLLECTION_NAME);
        } catch (Exception ex) {
            log.warn("Failed to load account seeds from MongoDB ({}/{}): {}", mongoUri, COLLECTION_NAME, ex.getMessage());
            return List.of();
        }
    }

    public long countAll() {
        return countByCategory(null);
    }

    public long countByCategory(String category) {
        MongoTemplate mongoTemplate = mongoTemplateProvider.getIfAvailable();
        if (mongoTemplate == null) {
            return 0L;
        }
        Query query = new Query();
        if (category != null && !category.isBlank()) {
            query.addCriteria(Criteria.where("category").is(category.trim().toUpperCase(Locale.ROOT)));
        }
        try {
            return mongoTemplate.count(query, FormSubmissionDocument.class, COLLECTION_NAME);
        } catch (Exception ex) {
            return 0L;
        }
    }

    public boolean isConnected() {
        MongoTemplate mongoTemplate = mongoTemplateProvider.getIfAvailable();
        if (mongoTemplate == null) {
            return false;
        }
        try {
            mongoTemplate.executeCommand("{ ping: 1 }");
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    public String getMongoUri() {
        return mongoUri;
    }

    public String getDatabaseName() {
        MongoTemplate mongoTemplate = mongoTemplateProvider.getIfAvailable();
        if (mongoTemplate != null) {
            try {
                return mongoTemplate.getDb().getName();
            } catch (Exception ignored) {
                // Fall back to URI parse below
            }
        }
        int slash = mongoUri.lastIndexOf('/');
        if (slash >= 0 && slash < mongoUri.length() - 1) {
            String tail = mongoUri.substring(slash + 1);
            int q = tail.indexOf('?');
            String dbName = q >= 0 ? tail.substring(0, q) : tail;
            if (!dbName.isBlank()) {
                return dbName;
            }
        }
        return "steal";
    }

    public String getCollectionName() {
        return COLLECTION_NAME;
    }
}
