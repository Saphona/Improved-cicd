package com.fouzan;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    static final String TITLE = "Built, scanned and shipped by a Jenkins pipeline";
    static final String MESSAGE = "This Spring Boot application is deployed to Kubernetes with Argo CD (GitOps).";

    @GetMapping("/")
    public String index(final Model model) {
        model.addAttribute("title", TITLE);
        model.addAttribute("msg", MESSAGE);
        return "index";
    }
}
