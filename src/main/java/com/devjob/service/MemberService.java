package com.devjob.service;

import com.devjob.domain.Member;
import com.devjob.dto.MemberJoinRequest;

public interface MemberService {

    Member join(MemberJoinRequest req);
}
