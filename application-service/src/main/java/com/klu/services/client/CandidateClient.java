package com.klu.services.client;

import com.klu.services.dto.CandidateDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "AUTH-SERVICE")
public interface CandidateClient {

    @GetMapping("/profile/{username}")
    CandidateDTO getCandidateProfile(@PathVariable("username") String username);
}
