
package com.spendsense.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class HomeController {

    @GetMapping("/")
    @ResponseBody
    public String home() {
        return """
                <html>
                    <head>
                        <title>SpendSense Student</title>
                    </head>
                    <body>
                        <h1>Welcome to SpendSense Student!</h1>
                        <p>Your student spending analysis system
                           is being developed.</p>
                    </body>
                </html>
                """;
    }
}
