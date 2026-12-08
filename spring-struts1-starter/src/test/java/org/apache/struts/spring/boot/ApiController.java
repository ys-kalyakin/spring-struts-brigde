package org.apache.struts.spring.boot;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Spring MVC endpoint used by the starter coexistence test.
 */
@RestController
class ApiController {

    @GetMapping("/api/ping")
    String ping() {
        return "pong";
    }

    @PostMapping("/api/upload")
    String upload(@RequestParam("file") MultipartFile file) {
        return "api:" + file.getOriginalFilename();
    }
}
