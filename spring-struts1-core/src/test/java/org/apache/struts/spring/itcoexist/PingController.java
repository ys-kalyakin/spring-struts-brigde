package org.apache.struts.spring.itcoexist;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint used to prove that non-Struts paths still reach Spring MVC
 * when the engine shares the same <code>DispatcherServlet</code>.
 */
@RestController
public class PingController {

    @GetMapping("/api/ping")
    public String ping() {
        return "pong";
    }
}
