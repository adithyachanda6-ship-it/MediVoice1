package com.medivoice.controller;

import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HomeController {
    @GetMapping("/home")
    public Map<String, String> home() {
        return Map.of("project", "MediVoice", "message", "Patient Feedback and Complaint Portal", "status", "Running Successfully");
    }

    /** Touching any endpoint sets the XSRF-TOKEN cookie; the JS client calls this before its first write. */
    @GetMapping("/csrf")
    public Map<String, Boolean> csrf() { return Map.of("ok", true); }
}
