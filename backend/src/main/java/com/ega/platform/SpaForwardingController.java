package com.ega.platform;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Client-side routes (e.g. /lessons/abc) are handled by the React router: forward them to index.html.
 * Paths with a dot (static files) and API/actuator paths are not matched.
 */
@Controller
class SpaForwardingController {

    @GetMapping({"/", "/{path:^(?!api|actuator)[^\\.]*}", "/{path:^(?!api|actuator)[^\\.]*}/**"})
    String forward() {
        return "forward:/index.html";
    }
}
