package app.proofpath.common;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Serves the single-page app for its client-side routes, so reloading a page works. */
@Controller
class SpaController {

    @GetMapping({"/gaps", "/postings", "/postings/{id}", "/applications", "/profile", "/settings"})
    String index() {
        return "forward:/index.html";
    }
}
