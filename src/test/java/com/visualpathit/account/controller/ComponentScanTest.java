package com.visualpathit.account.controller;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.web.bind.annotation.ControllerAdvice;

import com.visualpathit.account.GlobalExceptionHandler;

/** The component scan in appconfig-root.xml must reach the exception handler, or errors show as raw 500s. */
class ComponentScanTest {

    @Test
    void scanFindsGlobalExceptionHandler() throws Exception {
        String xml = Files.readString(Path.of("src/main/webapp/WEB-INF/appconfig-root.xml"));
        Matcher m = Pattern.compile("component-scan base-package=\"([^\"]+)\"").matcher(xml);
        assertTrue(m.find(), "component-scan not found");

        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(ControllerAdvice.class));
        boolean found = scanner.findCandidateComponents(m.group(1)).stream()
                .anyMatch(bd -> GlobalExceptionHandler.class.getName().equals(bd.getBeanClassName()));
        assertTrue(found, "GlobalExceptionHandler is outside the scanned package " + m.group(1));
    }
}
