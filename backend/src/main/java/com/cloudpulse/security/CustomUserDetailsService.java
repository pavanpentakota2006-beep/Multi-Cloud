package com.cloudpulse.security;

import com.cloudpulse.auth.OrganizationMember;
import com.cloudpulse.auth.OrganizationMemberRepository;
import com.cloudpulse.auth.User;
import com.cloudpulse.auth.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final OrganizationMemberRepository memberRepository;

    public CustomUserDetailsService(
            UserRepository userRepository,
            OrganizationMemberRepository memberRepository
    ) {
        this.userRepository = userRepository;
        this.memberRepository = memberRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        OrganizationMember member = memberRepository.findFirstByUserId(user.getId()).orElse(null);
        Long orgId = member != null ? member.getOrganization().getId() : 1L;
        String orgName = member != null ? member.getOrganization().getName() : "CloudPulse Enterprise";

        return new CustomUserDetails(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getRole(),
                orgId,
                orgName,
                user.isActive()
        );
    }
}
