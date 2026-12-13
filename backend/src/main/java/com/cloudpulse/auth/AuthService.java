package com.cloudpulse.auth;

import com.cloudpulse.audit.AuditEvent;
import com.cloudpulse.auth.dto.AuthDtos.*;
import com.cloudpulse.common.exception.ConflictException;
import com.cloudpulse.common.exception.ResourceNotFoundException;
import com.cloudpulse.common.exception.UnauthorizedException;
import com.cloudpulse.security.CustomUserDetails;
import com.cloudpulse.security.JwtService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final ApplicationEventPublisher eventPublisher;

    public AuthService(
            UserRepository userRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager,
            ApplicationEventPublisher eventPublisher
    ) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("An account with this email already exists");
        }

        // First registered user on a fresh instance receives ADMIN; subsequent public registrations default to VIEWER
        Role assignedRole = userRepository.count() == 0 ? Role.ADMIN : Role.VIEWER;

        User user = userRepository.save(new User(
                request.name().trim(),
                request.email().trim().toLowerCase(Locale.ROOT),
                passwordEncoder.encode(request.password()),
                assignedRole
        ));

        String orgName = (request.organizationName() != null && !request.organizationName().isBlank())
                ? request.organizationName().trim()
                : "CloudPulse Enterprise";
        String slug = orgName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");

        Organization org = organizationRepository.findBySlug(slug)
                .orElseGet(() -> organizationRepository.save(new Organization(orgName, slug, "ENTERPRISE")));

        memberRepository.save(new OrganizationMember(user, org, assignedRole));

        CustomUserDetails details = new CustomUserDetails(
                user.getId(), user.getName(), user.getEmail(), user.getPasswordHash(),
                user.getRole(), org.getId(), org.getName(), user.isActive()
        );
        String token = jwtService.generateToken(details);

        eventPublisher.publishEvent(new AuditEvent(
                user.getId(), user.getEmail(), "USER_REGISTERED", "USER",
                String.valueOf(user.getId()), "Registered with role " + assignedRole
        ));

        return new AuthResponse(token, "Bearer", toSummary(user, org));
    }

    public AuthResponse login(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim(), request.password())
        );

        CustomUserDetails details = (CustomUserDetails) auth.getPrincipal();
        if (!details.isEnabled()) {
            throw new UnauthorizedException("Account is disabled");
        }

        String token = jwtService.generateToken(details);
        User user = userRepository.findById(details.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        eventPublisher.publishEvent(new AuditEvent(
                user.getId(), user.getEmail(), "USER_LOGIN", "USER",
                String.valueOf(user.getId()), "Successful JWT authentication"
        ));

        return new AuthResponse(token, "Bearer", new UserSummary(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                details.getOrganizationId(),
                details.getOrganizationName(),
                user.isActive(),
                user.getCreatedAt()
        ));
    }

    @Transactional(readOnly = true)
    public UserSummary currentUser(CustomUserDetails details) {
        User user = userRepository.findById(details.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return new UserSummary(
                user.getId(), user.getName(), user.getEmail(), user.getRole(),
                details.getOrganizationId(), details.getOrganizationName(),
                user.isActive(), user.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<UserSummary> listOrganizationUsers(Long orgId) {
        return memberRepository.findAllByOrganizationId(orgId).stream()
                .map(m -> toSummary(m.getUser(), m.getOrganization()))
                .toList();
    }

    @Transactional
    public UserSummary updateUserRole(Long targetUserId, UpdateUserRoleRequest request, CustomUserDetails actor) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Target user not found"));

        if (request.role() != null) {
            target.setRole(request.role());
            memberRepository.findFirstByUserId(targetUserId).ifPresent(m -> {
                m.setRole(request.role());
                memberRepository.save(m);
            });
        }
        if (request.active() != null) {
            target.setActive(request.active());
        }
        userRepository.save(target);

        Organization org = memberRepository.findFirstByUserId(targetUserId)
                .map(OrganizationMember::getOrganization)
                .orElse(null);

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "USER_ROLE_UPDATED", "USER",
                String.valueOf(targetUserId),
                "Updated role=" + target.getRole() + ", active=" + target.isActive()
        ));

        return toSummary(target, org);
    }

    private UserSummary toSummary(User user, Organization org) {
        return new UserSummary(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                org != null ? org.getId() : 1L,
                org != null ? org.getName() : "CloudPulse Enterprise",
                user.isActive(),
                user.getCreatedAt()
        );
    }
}
