package com.ecommerce.project.security.jwt;

import com.ecommerce.project.security.service.UserDetailsImp;
import com.ecommerce.project.security.service.UserDetailsServiceImp;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;

@Component
public class AuthTokenFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(AuthTokenFilter.class);

    private final UserDetailsServiceImp userDetailsService;

    private final JwtUtils jwtUtils;

    AuthTokenFilter(UserDetailsServiceImp userDetailsService, JwtUtils jwtUtils) {
        this.userDetailsService = userDetailsService;
        this.jwtUtils = jwtUtils;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        log.debug("AuthTokenFilter called for URI: {}", request.getRequestURI());

        try {
            String jwt = parseJWT(request);
            log.info("Cookies: {}", Arrays.toString(request.getCookies()));
            log.info("JWT: {}", jwt);
            if(jwt != null && jwtUtils.validateAccessToken(jwt)) {
                Long userId =  jwtUtils.getUserIdFromAccessToken(jwt);
                UserDetails userDetails = (UserDetailsImp) userDetailsService.loadUserById(userId);
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities()
                );
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContextHolder.getContext().setAuthentication(authentication);
                log.debug("Roles from JWT: {}", userDetails.getAuthorities());
            }
        }
        catch (Exception e) {
            log.error(e.getMessage());
        }
        filterChain.doFilter(request, response);
    }

    private String parseJWT(HttpServletRequest request) {
        String jwtFromHeader = jwtUtils.getJwtFromHeader(request);
        if(jwtFromHeader != null) {
            return jwtFromHeader;
        }
        return null;
    }
}
