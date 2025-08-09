package com.resume.backend.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ResumeServiceImpl implements ResumeService {

    private final ChatClient chatClient; // Spring AI (Ollama/DeepSeek)
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ResumeServiceImpl(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    /** Entry point used by controller */
    @Override
    public Map<String, Object> generateResumeResponse(String userResumeDescription) throws IOException {
        // 1) Try AI
        Map<String, Object> aiData = tryAi(userResumeDescription);
        if (aiData != null && !aiData.isEmpty()) {
            return Map.of("data", aiData);
        }

        // 2) Fallback (heuristics) + normalize
        Map<String, Object> fb = heuristicExtract(userResumeDescription);
        fb = normalizeResumeData(fb);
        ensureDefaults(fb);
        return Map.of("data", fb);
    }

    /* ==================== AI PATH ==================== */

    private Map<String, Object> tryAi(String userResumeDescription) {
        try {
            // Load prompt verbatim, avoid StringTemplate collisions with JSON braces
            String template = loadResource("resume_prompt.txt");
            String promptText = template.replace("{{USER_INPUT}}",
                    Optional.ofNullable(userResumeDescription).orElse(""));

            // Call model
            String raw = chatClient
                    .prompt(promptText)   // String overload
                    .call()
                    .content();

            // Extract JSON (tolerates extra reasoning text)
            String json = extractJson(raw);
            if (json == null || json.isBlank()) return null;

            @SuppressWarnings("unchecked")
            Map<String, Object> map = objectMapper.readValue(json, Map.class);

            // Normalize shapes and ensure defaults
            map = normalizeResumeData(map);
            ensureDefaults(map);

            return map;
        } catch (Exception e) {
            // Any issue (model unavailable, bad JSON, etc.) -> fallback
            return null;
        }
    }

    /**
     * Try as-is, otherwise pull the outermost {...} block that parses as JSON.
     */
    private String extractJson(String raw) {
        if (raw == null) return null;
        try { objectMapper.readTree(raw); return raw; }
        catch (JsonProcessingException ignored) {}

        // Non-greedy balanced braces (flat/one-nesting safe). Good enough for LLM responses.
        Matcher m = Pattern.compile("\\{(?:[^{}]|\\{[^{}]*\\})*\\}", Pattern.DOTALL).matcher(raw);
        if (m.find()) {
            String candidate = m.group();
            try { objectMapper.readTree(candidate); return candidate; }
            catch (JsonProcessingException ignored) {}
        }
        return null;
    }

    private String loadResource(String name) throws IOException {
        var res = new ClassPathResource(name);
        if (!res.exists()) throw new IOException("Missing resource: " + name);
        try (var in = res.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /* ==================== NORMALIZATION & DEFAULTS ==================== */

    private Map<String, Object> normalizeResumeData(Map<String, Object> m) {
        Map<String, Object> out = new LinkedHashMap<>(m == null ? Map.of() : m);

        // Scalars
        ensureString(out, "name");
        ensureString(out, "email");
        ensureString(out, "phone");
        ensureString(out, "summary");

        // Skills -> List<String>
        out.put("skills", toListOfStrings(out.get("skills")));

        // Experience -> List<Map<String,Object>>, bullets -> List<String>
        List<Map<String, Object>> exp = toListOfMaps(out.get("experience"));
        for (Map<String, Object> e : exp) {
            ensureString(e, "role");
            ensureString(e, "company");
            ensureString(e, "duration");
            e.put("bullets", toListOfStrings(e.get("bullets")));
        }
        out.put("experience", exp);

        // Education -> List<Map<String,Object>>
        List<Map<String, Object>> edu = toListOfMaps(out.get("education"));
        for (Map<String, Object> ed : edu) {
            ensureString(ed, "degree");
            ensureString(ed, "school");
            ensureString(ed, "year");
        }
        out.put("education", edu);

        return out;
    }

    private void ensureDefaults(Map<String, Object> map) {
        if (isBlank(map.get("name")))   map.put("name", "Your Name");
        if (isBlank(map.get("email")))  map.put("email", "you@example.com");
        if (isBlank(map.get("phone")))  map.put("phone", "+1 000 000 0000");
        if (isBlank(map.get("summary"))) map.put("summary", "Professional summary");

        @SuppressWarnings("unchecked")
        List<String> skills = (List<String>) map.get("skills");
        if (skills == null || skills.isEmpty()) {
            map.put("skills", List.of("Java", "Spring Boot", "REST APIs", "SQL"));
        }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> exp = (List<Map<String, Object>>) map.get("experience");
        if (exp == null || exp.isEmpty()) {
            map.put("experience", List.of(
                    Map.of("role", "Software Engineer", "company", "Example",
                            "duration", "2022 — Present", "bullets", List.of("Built APIs")))
            );
        }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> edu = (List<Map<String, Object>>) map.get("education");
        if (edu == null || edu.isEmpty()) {
            map.put("education", List.of(
                    Map.of("degree", "B.Tech in Computer Science", "school", "Example University", "year", "2022")
            ));
        }
    }

    private boolean isBlank(Object o) {
        return o == null || String.valueOf(o).trim().isEmpty();
    }

    private void ensureString(Map<String, Object> map, String key) {
        Object v = map.get(key);
        map.put(key, v == null ? "" : String.valueOf(v));
    }

    @SuppressWarnings("unchecked")
    private List<String> toListOfStrings(Object o) {
        List<String> out = new ArrayList<>();
        if (o == null) return out;

        if (o instanceof List<?> l) {
            for (Object it : l) if (it != null) out.add(String.valueOf(it).trim());
            out.removeIf(String::isBlank);
            return out;
        }
        if (o instanceof String s) {
            for (String part : s.split(",")) {
                String t = part.trim();
                if (!t.isBlank()) out.add(t);
            }
            return out;
        }
        out.add(String.valueOf(o).trim());
        out.removeIf(String::isBlank);
        return out;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> toListOfMaps(Object o) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (o == null) return out;

        if (o instanceof List<?> l) {
            for (Object it : l) {
                Map<String, Object> mm = coerceMap(it);
                if (mm != null) out.add(mm);
            }
            return out;
        }
        if (o instanceof Map<?, ?> m) {
            Map<String, Object> mm = coerceMap(m);
            if (mm != null) out.add(mm);
            return out;
        }
        Map<String, Object> mm = new LinkedHashMap<>();
        mm.put("text", String.valueOf(o));
        out.add(mm);
        return out;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> coerceMap(Object it) {
        if (it instanceof Map<?, ?> m) {
            Map<String, Object> r = new LinkedHashMap<>();
            m.forEach((k, v) -> r.put(String.valueOf(k), v));
            return r;
        }
        if (it != null) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("text", String.valueOf(it));
            return r;
        }
        return null;
    }

    /* ==================== FALLBACK (HEURISTICS) ==================== */

    private Map<String, Object> heuristicExtract(String userResumeDescription) {
        Map<String, Object> data = new LinkedHashMap<>();
        String text = Optional.ofNullable(userResumeDescription).orElse("").trim();

        String name = guessName(text);
        String email = extractEmail(text);
        String phone = extractPhone(text);

        data.put("name", name.isBlank() ? "Your Name" : name);
        data.put("email", email.isBlank() ? "you@example.com" : email);
        data.put("phone", phone.isBlank() ? "+1 000 000 0000" : phone);

        data.put("summary", buildSummary(text, name));

        List<String> skills = extractListByLabel(text, "skills");
        if (skills.isEmpty()) skills = Arrays.asList("Java", "Spring Boot", "REST APIs", "SQL");
        data.put("skills", skills);

        List<Map<String, Object>> experience = extractExperience(text);
        if (experience.isEmpty()) {
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("role", "Software Engineer");
            e.put("company", "Example Corp");
            e.put("duration", "2022 — Present");
            e.put("bullets", Arrays.asList(
                    "Built and maintained RESTful APIs in Spring Boot.",
                    "Improved performance and reliability of core services."
            ));
            experience.add(e);
        }
        data.put("experience", experience);

        List<Map<String, Object>> education = extractEducation(text);
        if (education.isEmpty()) {
            Map<String, Object> ed = new LinkedHashMap<>();
            ed.put("degree", "B.Tech in Computer Science");
            ed.put("school", "Example University");
            ed.put("year", "2022");
            education.add(ed);
        }
        data.put("education", education);

        return data;
    }

    private String guessName(String text) {
        if (text == null || text.isBlank()) return "";
        String firstLine = text.split("\\R", 2)[0];
        if (firstLine.split("\\s+").length <= 4 && firstLine.matches("[A-Za-z .\\-']+")) {
            return firstLine.trim();
        }
        return "";
    }

    private String extractEmail(String text) {
        if (text == null) return "";
        Matcher m = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}").matcher(text);
        return m.find() ? m.group() : "";
    }

    private String extractPhone(String text) {
        if (text == null) return "";
        Matcher m = Pattern.compile("(\\+\\d{1,3}[ \\-]?)?\\d{3,4}[ \\-]?\\d{3}[ \\-]?\\d{3,4}").matcher(text);
        return m.find() ? m.group() : "";
    }

    private List<String> extractListByLabel(String text, String label) {
        List<String> list = new ArrayList<>();
        if (text == null) return list;
        Pattern p = Pattern.compile("(?im)^" + Pattern.quote(label) + "\\s*:\\s*(.+)$");
        Matcher m = p.matcher(text);
        if (m.find()) {
            String s = m.group(1);
            for (String part : s.split(",")) {
                String trimmed = part.trim();
                if (!trimmed.isBlank()) list.add(trimmed);
            }
        }
        return list;
    }

    private List<Map<String, Object>> extractExperience(String text) {
        List<Map<String, Object>> items = new ArrayList<>();
        if (text == null) return items;
        // Lines like: Role @ Company (2020-2022) - did X; did Y
        Pattern p = Pattern.compile("(?im)^(.+?)\\s*@\\s*(.+?)\\s*\\((.+?)\\)\\s*-\\s*(.+)$");
        Matcher m = p.matcher(text);
        while (m.find()) {
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("role", m.group(1).trim());
            e.put("company", m.group(2).trim());
            e.put("duration", m.group(3).trim());
            String bullets = m.group(4);
            List<String> bl = new ArrayList<>();
            for (String b : bullets.split(";")) {
                String t = b.trim();
                if (!t.isBlank()) bl.add(t);
            }
            if (bl.isEmpty() && !bullets.isBlank()) bl.add(bullets.trim());
            e.put("bullets", bl);
            items.add(e);
        }
        return items;
    }

    private List<Map<String, Object>> extractEducation(String text) {
        List<Map<String, Object>> items = new ArrayList<>();
        if (text == null) return items;
        // Lines like: B.Tech, ABC University, 2022
        Pattern p = Pattern.compile("(?im)^([A-Za-z .]+),\\s*([A-Za-z .]+),\\s*(\\d{4})$");
        Matcher m = p.matcher(text);
        while (m.find()) {
            Map<String, Object> ed = new LinkedHashMap<>();
            ed.put("degree", m.group(1).trim());
            ed.put("school", m.group(2).trim());
            ed.put("year", m.group(3).trim());
            items.add(ed);
        }
        return items;
    }

    private String buildSummary(String text, String name) {
        if (text == null || text.isBlank()) {
            return "Results-driven engineer with experience delivering reliable software products.";
        }
        return (name == null || name.isBlank() ? "Professional" : name) +
                " with hands-on experience across backend development and modern tooling.";
    }
}
