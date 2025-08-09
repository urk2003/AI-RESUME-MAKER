package com.resume.backend.controller;

import com.resume.backend.service.ResumeRequest;
import com.resume.backend.service.ResumeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.io.IOException;
import java.util.Map;

@Controller
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @GetMapping({"/", "/resume"})
    public String home(Model model) {
        model.addAttribute("resumeRequest", new ResumeRequest(""));
        return "resume";
    }

    @PostMapping("/generate")
    public String generateResume(@ModelAttribute ResumeRequest resumeRequest, Model model) {
        try {
            Map<String, Object> resumeData =
                    resumeService.generateResumeResponse(resumeRequest.userDescription());
            model.addAttribute("resumeData", resumeData.get("data"));
        } catch (IOException e) {
            e.printStackTrace();
            model.addAttribute("error",
                    "Sorry, an error occurred while generating the resume.");
        }
        model.addAttribute("resumeRequest", resumeRequest);
        return "resume";
    }
}
