package com.kqm.publishing.module.security;

import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.security.JwtAuthenticationFilter;
import com.kqm.publishing.common.security.JwtService;
import com.kqm.publishing.common.security.SecurityConfig;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.*;
import com.kqm.publishing.module.admin.controller.AdminController;
import com.kqm.publishing.module.audit.service.AuditService;
import com.kqm.publishing.module.content.adapter.CloudinaryImageService;
import com.kqm.publishing.module.content.adapter.PdfLogoWatermarkService;
import com.kqm.publishing.module.content.port.ObjectStoragePort;
import com.kqm.publishing.module.devices.service.DeviceService;
import com.kqm.publishing.module.notifications.service.NotificationService;
import com.kqm.publishing.module.orders.service.OrderPaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class})
@EnableConfigurationProperties(AppProperties.class)
@TestPropertySource(properties = {
    "app.security.jwt-secret=0123456789abcdef0123456789abcdef0123456789abcdef",
    "app.security.access-token-ttl-seconds=900",
    "app.cors.allowed-origins=http://localhost:3000"
})
class AdminRbacSecurityTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;

    @MockitoBean private BookMongoRepository bookRepo;
    @MockitoBean private BookContentVersionMongoRepository versionRepo;
    @MockitoBean private AuthorMongoRepository authorRepo;
    @MockitoBean private CategoryMongoRepository categoryRepo;
    @MockitoBean private UserMongoRepository userRepo;
    @MockitoBean private OrderMongoRepository orderRepo;
    @MockitoBean private PaymentMongoRepository paymentRepo;
    @MockitoBean private CouponMongoRepository couponRepo;
    @MockitoBean private DeviceReplacementRequestMongoRepository replacementRepo;
    @MockitoBean private CloudinaryImageService cloudinaryImageService;
    @MockitoBean private PdfLogoWatermarkService pdfLogoWatermarkService;
    @MockitoBean private ReviewMongoRepository reviewRepo;
    @MockitoBean private WebsiteContentMongoRepository cmsRepo;
    @MockitoBean private AppSettingMongoRepository settingRepo;
    @MockitoBean private AuditLogMongoRepository auditRepo;
    @MockitoBean private RoleMongoRepository roleRepo;
    @MockitoBean private DeviceService deviceService;
    @MockitoBean private NotificationService notificationService;
    @MockitoBean private OrderPaymentService orderPaymentService;
    @MockitoBean private ObjectStoragePort objectStorage;
    @MockitoBean private AuditService auditService;

    @Test
    void customerCannotAccessAdminDashboard() throws Exception {
        org.mockito.Mockito.when(userRepo.findById("u-1")).thenReturn(java.util.Optional.of(
                new com.kqm.publishing.infrastructure.persistence.mongo.document.UserDoc()));
        String customerToken = jwtService.issueCustomerAccessToken("u-1", "reader@example.com", "dev-1");
        mockMvc.perform(get("/api/v1/admin/dashboard/summary")
                .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isForbidden());
    }

    @Test
    void readOnlyAnalystCanReadSummaryButCannotRefundOrders() throws Exception {
        String analystToken = jwtService.issueAdminAccessToken("adm-1", "analyst@pathologyprasunna.com", List.of("ROLE_READ_ONLY_ANALYST"));

        mockMvc.perform(get("/api/v1/admin/dashboard/summary")
                .header("Authorization", "Bearer " + analystToken))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/admin/orders/ord-1/refund")
                .header("Authorization", "Bearer " + analystToken)
                .contentType("application/json")
                .content("{\"reason\":\"test\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void financeManagerCanIssueRefund() throws Exception {
        String financeToken = jwtService.issueAdminAccessToken("adm-2", "finance@pathologyprasunna.com", List.of("ROLE_FINANCE_MANAGER"));

        mockMvc.perform(post("/api/v1/admin/orders/ord-1/refund")
                .header("Authorization", "Bearer " + financeToken)
                .contentType("application/json")
                .content("{\"reason\":\"duplicate payment\"}"))
            .andExpect(status().isOk());
    }
}
