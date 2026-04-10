package com.example.koogagent.agent;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;

    @PostMapping("/run")
    public Map<String, String> run(@RequestBody Map<String, String> request) {
        String input = request.get("input");
        String result = agentService.run(input);
        return Map.of("result", result);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "agent", "koog-anthropic");
    }
}
