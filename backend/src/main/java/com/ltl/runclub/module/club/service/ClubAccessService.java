package com.ltl.runclub.module.club.service;

import com.ltl.runclub.common.auth.UserContext;
import com.ltl.runclub.common.exception.ForbiddenException;
import com.ltl.runclub.module.club.entity.Club;
import com.ltl.runclub.module.club.entity.ClubMember;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 跑团数据范围校验：所有跑团内写操作统一经此服务，不只做菜单隐藏。
 */
@Service
@RequiredArgsConstructor
public class ClubAccessService {

    private final ClubService clubService;
    private final MemberService memberService;

    public void requireMember(Long clubId) {
        if (UserContext.require().getRoles().contains("ADMIN")) return;
        memberService.getMember(clubId, UserContext.requireUserId());
    }

    public void requireManager(Long clubId) {
        if (UserContext.require().getRoles().contains("ADMIN")) return;
        Club club = clubService.getOrThrow(clubId);
        Long userId = UserContext.requireUserId();
        if (userId.equals(club.getOwnerId())) return;
        ClubMember member = memberService.getMember(clubId, userId);
        if (member.getClubRole() == null || member.getClubRole() != 1 && member.getClubRole() != 2) {
            throw new ForbiddenException("仅本跑团团长或管理员可操作");
        }
    }

    public void requireOwner(Long clubId) {
        if (UserContext.require().getRoles().contains("ADMIN")) return;
        Club club = clubService.getOrThrow(clubId);
        if (!UserContext.requireUserId().equals(club.getOwnerId())) {
            throw new ForbiddenException("仅本跑团团长可转让团长");
        }
    }
}
