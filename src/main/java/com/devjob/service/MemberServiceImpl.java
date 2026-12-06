package com.devjob.service;

import com.devjob.domain.Member;
import com.devjob.dto.MemberJoinRequest;
import com.devjob.exception.BusinessException;
import com.devjob.exception.ErrorCode;
import com.devjob.mapper.MemberEntityMapper;
import com.devjob.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberServiceImpl implements MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public Member join(MemberJoinRequest req) {
        if (memberRepository.existsByEmail(req.email())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }

        Member member = Member.join(req.email(), passwordEncoder.encode(req.password()));
        return MemberEntityMapper.toDomain(memberRepository.save(
                MemberEntityMapper.toEntity(member)));
    }
}
