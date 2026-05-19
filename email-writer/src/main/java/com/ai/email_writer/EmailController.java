package com.ai.email_writer;

import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

// Import the specific tools Java was missing
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
@RequestMapping("/api/email")
@AllArgsConstructor
@CrossOrigin(origins = "*")
public class EmailController {

    private final EmailGeneratorService emailGeneratorService;

    // 1. ADD THIS LINE: You must declare the repository so it can be used below
    private final EmailRepository emailRepository;

    @PostMapping("/generate")
    public String generateReply(@RequestBody EmailRequest emailRequest) {
        return emailGeneratorService.generateEmailReply(emailRequest);
    }

    @GetMapping("/history")
    public List<EmailDraft> getHistory() {
        return emailGeneratorService.getAllHistory();
    }

    // 2. FIXED: This will no longer be red because the imports and field are added
    @DeleteMapping("/{id}")
    public void deleteDraft(@PathVariable Long id) {
        emailRepository.deleteById(id);
    }
}