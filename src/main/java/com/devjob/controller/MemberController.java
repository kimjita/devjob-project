package com.devjob.controller;

import com.devjob.dto.ApiResponse;
import com.devjob.dto.MemberJoinRequest;
import com.devjob.dto.MemberResponse;
import com.devjob.mapper.MemberDtoMapper;
import com.devjob.service.MemberService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
@Tag(name = "회원", description = "Member API")
public class MemberController {

    private final MemberService memberService;

    @Operation(summary = "회원가입", description = "중복을 확인하고 BCrpyt로 암호화해 저장합니다")
    @PostMapping("/join")
    public ResponseEntity<ApiResponse<MemberResponse>> join(
            @RequestBody @Valid MemberJoinRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(MemberDtoMapper.toResponse(memberService.join(req))));
    }
}
