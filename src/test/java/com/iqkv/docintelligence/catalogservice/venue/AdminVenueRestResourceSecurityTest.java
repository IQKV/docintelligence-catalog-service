package com.iqkv.docintelligence.catalogservice.venue;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.iqkv.docintelligence.catalogservice.CatalogServiceApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Security contract for the admin venue endpoints.
 *
 * <p>MockMvc is built from the web application context directly so the full security chain runs
 * in the real order. The path is under {@code /admin/}, so {@code TenantExtractionFilter} does
 * not run and {@code SecurityConfig} enforces the {@code PLATFORM_ADMIN} authority — the
 * {@code {tenantKey}} path variable is handled by the controller, not the tenant filter.
 */
@SpringBootTest(classes = {CatalogServiceApplication.class})
@ActiveProfiles("test")
class AdminVenueRestResourceSecurityTest {

  private static final String ADMIN_PATH = "/api/v1/catalog/admin/xk7f2b9a/venues";
  private static final String UUID_ZERO = "00000000-0000-0000-0000-000000000001";

  @Autowired
  private WebApplicationContext webApplicationContext;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
        .apply(springSecurity())
        .build();
  }

  @Test
  @DisplayName("Admin venue search rejects an anonymous caller")
  void adminSearchRejectsAnonymous() throws Exception {
    mockMvc.perform(get(ADMIN_PATH))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("Admin venue detail rejects an anonymous caller")
  void adminDetailRejectsAnonymous() throws Exception {
    mockMvc.perform(get(ADMIN_PATH + "/" + UUID_ZERO))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("Admin venue create rejects an anonymous caller")
  void adminCreateRejectsAnonymous() throws Exception {
    mockMvc.perform(post(ADMIN_PATH)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Grand Hall\",\"source\":\"MANUAL\"}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("Admin venue delete rejects an anonymous caller")
  void adminDeleteRejectsAnonymous() throws Exception {
    mockMvc.perform(delete(ADMIN_PATH + "/" + UUID_ZERO))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("Admin venue metadata history rejects an anonymous caller")
  void adminMetadataHistoryRejectsAnonymous() throws Exception {
    mockMvc.perform(get(ADMIN_PATH + "/" + UUID_ZERO + "/metadata/max_total/history"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("Admin venue endpoints reject a caller without PLATFORM_ADMIN")
  @WithMockUser(authorities = "MEMBER")
  void adminEndpointsRejectNonPlatformAdmin() throws Exception {
    mockMvc.perform(get(ADMIN_PATH))
        .andExpect(status().isForbidden());
  }
}
