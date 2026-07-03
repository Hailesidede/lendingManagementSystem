package com.loanmanagement.system.domains.notification.strategy;

import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class TemplateCompiler {
    public String compile(String templateText, Map<String, String> variables) {
        if (templateText == null || variables == null || variables.isEmpty()) {
            return templateText;
        }
        String compiledText = templateText;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            String placeholder = "{" + entry.getKey() + "}";
            String replacement = entry.getValue() != null ? entry.getValue() : "";
            compiledText = compiledText.replace(placeholder, replacement);
        }
        return compiledText;
    }
}
