package com.careerpilot.ai.service;

import com.careerpilot.ai.api.MatchRequest;
import com.careerpilot.ai.api.MatchResponse;
import org.springframework.stereotype.Service;

@Service
public class AiMatchingService {
    private final HybridMatchingEngine engine;

    public AiMatchingService(HybridMatchingEngine engine) {
        this.engine = engine;
    }

    public MatchResponse match(MatchRequest input) {
        return engine.match(input);
    }
}
