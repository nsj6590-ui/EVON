
package kh.evion.tips.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/tips")
public class TipsController {

    // 활용팁 목록
    @GetMapping({"/list", "/lis"})
    public String tipsList() {
        return "views/tips/list";
    }

    // 매거진 상세
    @GetMapping("/magazine")
    public String tipsMagazine() {
        return "views/tips/magazine";
        
        
        
        
        
        
        
        
        
        
    }
}
