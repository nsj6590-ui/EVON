
package kh.evion.tips.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/tips")
public class TipsController {

    @GetMapping({"/list", "/lis"})
    public String tipsList() {
        return "views/tips/list";
    }

    @GetMapping("/magazine")
    public String tipsMagazine() {
        return "views/tips/magazine";
    }
}
