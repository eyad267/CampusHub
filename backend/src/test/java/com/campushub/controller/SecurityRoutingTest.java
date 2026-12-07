package com.campushub.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.campushub.config.RoleBasedLoginSuccessHandler;
import com.campushub.config.SecurityConfig;
import com.campushub.repository.UserRepository;
import com.campushub.service.EventService;
import com.campushub.service.NotificationService;
import com.campushub.service.UserService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {HomeController.class, AuthController.class})
@Import({SecurityConfig.class, RoleBasedLoginSuccessHandler.class, CurrentUserAdvice.class})
class SecurityRoutingTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EventService eventService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private NotificationService notificationService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void homePageIsPublic() throws Exception {
        when(eventService.getFeaturedEvents()).thenReturn(List.of());
        when(eventService.getAllCategories()).thenReturn(List.of("Technology"));
        when(eventService.countEvents()).thenReturn(0L);
        when(eventService.countTotalAvailableTickets()).thenReturn(0);

        mockMvc.perform(get("/"))
                .andExpect(status().isOk());
    }

    @Test
    void loginPageIsPublic() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk());
    }

    @Test
    void unauthenticatedDashboardRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void studentCannotAccessAdminDashboard() throws Exception {
        when(userService.findByEmail("sara.ahmed@campushub.edu")).thenReturn(Optional.empty());

        mockMvc.perform(get("/admin/dashboard")
                        .with(user("sara.ahmed@campushub.edu").roles("STUDENT")))
                .andExpect(status().isForbidden());
    }
}
