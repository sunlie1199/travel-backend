package com.travel;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.module.auth.dto.LoginRequest;
import com.travel.module.destination.dto.DestinationRequest;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.HttpMethod;
import com.travel.module.auth.security.TravelPrincipal;
import com.travel.module.auth.entity.User;
import java.math.BigDecimal;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import java.util.Arrays;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TravelApplicationTests {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0.33")
            .withDatabaseName("travel")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("travel.bootstrap-password", () -> "admin123");
        registry.add("minio.access-key", () -> "test-only");
        registry.add("minio.secret-key", () -> "test-only");
        registry.add("spring.datasource.url",
                () -> mysql.getJdbcUrl() + "?allowMultiQueries=true&useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai");
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        registry.add("spring.sql.init.mode", () -> "always");
        registry.add("spring.sql.init.schema-locations", () -> "classpath:db/schema.sql,classpath:db/workspace.sql,classpath:db/journal.sql,classpath:db/trips.sql");
        registry.add("spring.sql.init.continue-on-error", () -> "true");
    }

    @org.springframework.boot.test.mock.mockito.MockBean
    private com.travel.common.config.MinioInitializer minioInitializer;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static String token;
    private static String destinationId;

    @Test
    @Order(1)
    @DisplayName("登录接口 - 使用默认账号登录成功")
    void testLogin() throws Exception {
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("admin");
        loginRequest.setPassword("admin123");

        String response = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.token").exists())
                .andExpect(jsonPath("$.data.user.username").value("admin"))
                .andReturn().getResponse().getContentAsString();

        token = objectMapper.readTree(response).get("data").get("token").asText();
        Assertions.assertNotNull(token, "Token不应为空");
    }

    @Test
    @Order(2)
    @DisplayName("登录接口 - 错误密码登录失败")
    void testLoginFail() throws Exception {
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("admin");
        loginRequest.setPassword("wrongpassword");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @Order(3)
    @DisplayName("新增目的地 - 需要认证")
    void testCreateDestination() throws Exception {
        DestinationRequest request = buildDestinationRequest("male");

        String response = mockMvc.perform(post("/destinations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("昆明"))
                .andExpect(jsonPath("$.data.region").value("云南"))
                .andReturn().getResponse().getContentAsString();

        destinationId = objectMapper.readTree(response).get("data").get("id").asText();
    }

    @Test
    @Order(4)
    @DisplayName("新增目的地 - 未认证拒绝访问")
    void testCreateDestinationUnauthorized() throws Exception {
        DestinationRequest request = buildDestinationRequest("male");

        mockMvc.perform(post("/destinations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(5)
    @DisplayName("获取所有目的地")
    void testGetAllDestinations() throws Exception {
        mockMvc.perform(get("/destinations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].name").value("昆明"))
                .andExpect(jsonPath("$.data[0].coordinates").exists());
    }

    @Test
    @Order(6)
    @DisplayName("按地区筛选目的地")
    void testGetDestinationsByRegion() throws Exception {
        mockMvc.perform(get("/destinations?region=云南"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].region").value("云南"));
    }

    @Test
    @Order(7)
    @DisplayName("获取单个目的地")
    void testGetDestinationById() throws Exception {
        mockMvc.perform(get("/destinations/" + destinationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("昆明"));
    }

    @Test
    @Order(8)
    @DisplayName("获取不存在的目的地")
    void testGetDestinationNotFound() throws Exception {
        mockMvc.perform(get("/destinations/nonexistent-id"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    @Order(9)
    @DisplayName("更新目的地")
    void testUpdateDestination() throws Exception {
        DestinationRequest request = buildDestinationRequest("both");
        request.setName("昆明（更新）");

        mockMvc.perform(put("/destinations/" + destinationId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("昆明（更新）"));
    }

    @Test
    @Order(10)
    @DisplayName("获取旅行者资料")
    void testGetTravelerProfile() throws Exception {
        mockMvc.perform(get("/travelers/male"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value("male"))
                .andExpect(jsonPath("$.data.destinations").isArray());
    }

    @Test
    @Order(11)
    @DisplayName("获取旅行统计数据")
    void testGetStats() throws Exception {
        mockMvc.perform(get("/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.sharedCount").exists())
                .andExpect(jsonPath("$.data.totalRegions").exists());
    }

    @Test
    @Order(12)
    @DisplayName("获取共同足迹")
    void testGetSharedFootprints() throws Exception {
        mockMvc.perform(get("/shared"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    @Order(13)
    @DisplayName("删除目的地")
    void testDeleteDestination() throws Exception {
        mockMvc.perform(delete("/destinations/" + destinationId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Autowired
    private com.travel.module.auth.mapper.UserMapper users;
    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder encoder;

    @Test
    @Order(14)
    void privateTasksAndAdminRightsAreIsolated() throws Exception {
        var member = new com.travel.module.auth.entity.User();
        member.setUsername("traveler");
        member.setPassword(encoder.encode("fixture-only"));
        users.insert(member);
        String result = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"traveler\",\"password\":\"fixture-only\"}"))
                .andExpect(jsonPath("$.data.user.role").value("USER"))
                .andReturn().getResponse().getContentAsString();
        String bearer = "Bearer " + objectMapper.readTree(result).at("/data/token").asText();
        String base = "/workspace/tasks";
        String day = "2026-12-26";
        String body = objectMapper.writeValueAsString(java.util.Map.of(
                "day", day, "title", "first", "done", false, "ownerId", -1));
        mockMvc.perform(get(base).param("day", day)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/destinations").header("Authorization", bearer))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/file/delete").header("Authorization", bearer))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/auth/me").header("Authorization", bearer))
                .andExpect(jsonPath("$.data.username").value("traveler"));
        var response = mockMvc.perform(post(base).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.code").value(200)).andReturn().getResponse();
        String path = base + "/" + objectMapper.readTree(response.getContentAsString()).at("/data/id").asText();
        mockMvc.perform(get(base).header("Authorization", bearer).param("day", day))
                .andExpect(jsonPath("$.data[0].title").value("first"));
        mockMvc.perform(get(base).header("Authorization", "Bearer " + token).param("day", day))
                .andExpect(jsonPath("$.data").isEmpty());
        mockMvc.perform(put(path).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.code").value(404));
        mockMvc.perform(delete(path).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value(404));
        mockMvc.perform(put(path).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body.replace("false", "true")))
                .andExpect(jsonPath("$.data.done").value(true));
        mockMvc.perform(delete(path).header("Authorization", bearer))
                .andExpect(jsonPath("$.code").value(200));
    }

    private TravelPrincipal journalAccount(String name, boolean admin) {
        User account = new User();
        account.setUsername(name);
        account.setPassword(encoder.encode("test-only"));
        users.insert(account);
        return new TravelPrincipal(account, admin);
    }

    @Test
    @Order(15)
    void journalCalendarAndPhotosArePrivate() throws Exception {
        var owner = journalAccount("journal-owner", false);
        var other = journalAccount("journal-other", true);
        String base = "/workspace/journal";
        var draft = objectMapper.createObjectNode();
        draft.put("day", "2024-02-29").put("time", "18:15").put("category", "TRAVEL")
                .put("title", "Evening").put("content", "湖边散步").put("revision", 0).putArray("photos");
        var json = new MockMultipartFile("draft", "draft.json", "application/json", objectMapper.writeValueAsBytes(draft));
        var out = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(4, 3, 1), "png", out);
        var photo = new MockMultipartFile("files", "walk.png", "image/png", out.toByteArray());

        mockMvc.perform(get(base + "/calendar").param("month", "2024-02-01"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(multipart(base).file(json).file(new MockMultipartFile("files", new byte[]{1})).with(user(owner)))
                .andExpect(jsonPath("$.code").value(400));
        var created = mockMvc.perform(multipart(base).file(json).file(photo).with(user(owner)))
                .andExpect(jsonPath("$.code").value(200)).andReturn().getResponse();
        String id = objectMapper.readTree(created.getContentAsByteArray()).path("data").asText();
        String entry = base + "/" + id;
        for (var principal : java.util.List.of(owner, other)) {
            mockMvc.perform(get(base + "/calendar").param("month", "2024-02-01").with(user(principal)))
                    .andExpect(jsonPath("$.data.length()").value(principal == owner ? 1 : 0));
        }
        var result = mockMvc.perform(post(base + "/search").with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"keyword\":\"湖边\",\"category\":\"TRAVEL\"}"))
                .andExpect(jsonPath("$.data.total").value(1)).andReturn().getResponse();
        String image = base + "/photos/" + objectMapper.readTree(result.getContentAsByteArray())
                .at("/data/items/0/photos/0").asText();
        mockMvc.perform(get(image).with(user(owner))).andExpect(content().bytes(out.toByteArray()));
        mockMvc.perform(get(image).param("small", "true").with(user(other))).andExpect(status().isNotFound());
        mockMvc.perform(get(image).with(user(other))).andExpect(status().isNotFound());
        mockMvc.perform(multipart(HttpMethod.PUT, entry).file(json).with(user(owner)))
                .andExpect(jsonPath("$.code").value(409));
        mockMvc.perform(delete(entry).param("revision", "1").with(user(other)))
                .andExpect(jsonPath("$.code").value(404));
        mockMvc.perform(delete(entry).param("revision", "1").with(user(owner)))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(image).with(user(owner))).andExpect(status().isNotFound());
    }

    @Test
    @Order(16)
    void tripPlanningAndAccountingStayIsolated() throws Exception {
        var owner = journalAccount("trip-owner", false);
        var other = journalAccount("trip-other", true);
        String root = "/workspace/trips";
        String body = """
                {"title":"Lake","origin":"A","destination":"B","start":"2028-02-28","end":"2028-03-01",
                 "companions":"2","preferences":"slow","budget":500.25,"status":"DRAFT"}
                """;
        mockMvc.perform(get(root)).andExpect(status().isUnauthorized());
        var result = mockMvc.perform(post(root).with(user(owner)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.code").value(200)).andReturn().getResponse();
        String id = objectMapper.readTree(result.getContentAsByteArray()).path("data").asText();
        String path = root + "/" + id;
        String stops = """
                {"stops":[{"time":"09:10","place":"Lake","notes":"","status":"VISITED"},
                          {"time":"","place":"Cafe","notes":"","status":"SKIPPED"}]}
                """;
        mockMvc.perform(get(path).with(user(other))).andExpect(jsonPath("$.code").value(404));
        mockMvc.perform(put(path + "/days/2028-02-29?revision=1").with(user(other))
                .contentType(MediaType.APPLICATION_JSON).content(stops)).andExpect(jsonPath("$.code").value(404));
        mockMvc.perform(put(path + "/days/2028-03-02?revision=1").with(user(owner))
                .contentType(MediaType.APPLICATION_JSON).content(stops)).andExpect(jsonPath("$.code").value(400));
        mockMvc.perform(put(path + "/days/2028-02-29?revision=1").with(user(owner))
                .contentType(MediaType.APPLICATION_JSON).content(stops)).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(delete(path + "?revision=1").with(user(owner))).andExpect(jsonPath("$.code").value(409));
        mockMvc.perform(put(path + "?revision=2").with(user(owner)).contentType(MediaType.APPLICATION_JSON)
                .content(body.replace("2028-02-28","2028-03-01"))).andExpect(jsonPath("$.code").value(400));
        String expense = """
                {"day":"2028-02-29","description":"Lunch","category":"FOOD","amount":20.15}
                """;
        mockMvc.perform(post(path + "/expenses?revision=2").with(user(owner))
                .contentType(MediaType.APPLICATION_JSON).content(expense)).andExpect(jsonPath("$.code").value(200));
        var detail = mockMvc.perform(get(path).with(user(owner)))
                .andExpect(jsonPath("$.data.trip.spent").value(20.15))
                .andExpect(jsonPath("$.data.trip.visited").value(1))
                .andExpect(jsonPath("$.data.stops[0].place").value("Lake"))
                .andExpect(jsonPath("$.data.stops[1].status").value("SKIPPED")).andReturn().getResponse();
        String bill = path + "/expenses/" + objectMapper.readTree(detail.getContentAsByteArray()).at("/data/expenses/0/id").asText();
        mockMvc.perform(put(bill + "?revision=3").with(user(owner)).contentType(MediaType.APPLICATION_JSON)
                .content(expense.replace("20.15","30.20"))).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(delete(bill + "?revision=4").with(user(owner))).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(root).with(user(owner))).andExpect(jsonPath("$.data[0].spent").value(0));
        mockMvc.perform(delete(path + "?revision=5").with(user(owner))).andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(17)
    void deletingTripKeepsPrivateJournal() throws Exception {
        var owner = journalAccount("diary-trip", false);
        var other = journalAccount("diary-trip-other", false);
        String base = "/workspace/trips";
        String journal = "/workspace/journal";
        var trip = mockMvc.perform(post(base).with(user(owner)).contentType(MediaType.APPLICATION_JSON).content("""
                {"title":"Test","origin":"","destination":"West","start":"2027-01-01","end":"2027-01-01",
                 "companions":"","preferences":"","budget":0,"status":"DRAFT"}
                """)).andReturn().getResponse();
        String id = objectMapper.readTree(trip.getContentAsByteArray()).path("data").asText();
        var draft = objectMapper.createObjectNode();
        draft.put("day","2027-01-01").put("time","12:00").put("category","TRAVEL").put("tripId",id)
                .put("title","Lunch").put("content","food").putArray("photos");
        var part = new MockMultipartFile("draft","draft.json","application/json", objectMapper.writeValueAsBytes(draft));
        mockMvc.perform(multipart(journal).file(part).with(user(other))).andExpect(jsonPath("$.code").value(404));
        var saved = mockMvc.perform(multipart(journal).file(part).with(user(owner)))
                .andExpect(jsonPath("$.code").value(200)).andReturn().getResponse();
        String entry = objectMapper.readTree(saved.getContentAsByteArray()).path("data").asText();
        String filter = objectMapper.createObjectNode().put("tripId",id).toString();
        mockMvc.perform(post(journal + "/search").with(user(owner)).contentType(MediaType.APPLICATION_JSON)
                .content(filter)).andExpect(jsonPath("$.data.total").value(1));
        var changed = new MockMultipartFile("draft","draft.json","application/json",
                objectMapper.writeValueAsBytes(draft.put("revision",1).put("day","2027-01-02")));
        mockMvc.perform(multipart(HttpMethod.PUT,journal + "/" + entry).file(changed).with(user(owner)))
                .andExpect(jsonPath("$.code").value(400));
        String link = base + "/" + id + "/journals/" + entry;
        mockMvc.perform(delete(link).with(user(owner))).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post(link).with(user(owner))).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(delete(base + "/" + id + "?revision=1").with(user(owner))).andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post(journal + "/search").with(user(owner)).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(jsonPath("$.data.total").value(1));
    }

    private DestinationRequest buildDestinationRequest(String owner) {
        DestinationRequest request = new DestinationRequest();
        request.setName("昆明");
        request.setRegion("云南");
        request.setCountry("中国");
        request.setStatus("visited");
        request.setDescription("春城昆明，四季如春，是中国云南省的省会城市。");
        request.setHighlights(Arrays.asList("滇池观鸥", "西山龙门", "翠湖公园"));
        request.setBestSeason("3月–10月");
        request.setLatitude(new BigDecimal("25.0389"));
        request.setLongitude(new BigDecimal("102.7183"));
        request.setRating(new BigDecimal("4.5"));
        request.setTags(Arrays.asList("春城", "少数民族文化", "自然风光"));
        request.setOwner(owner);
        return request;
    }
}
