package com.campus.cats.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;
import java.net.URI;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;

@Service
public class CampusMapService {
    public static final String CAMPUS_NAME = "华东师范大学（中北校区）";
    public static final String CAMPUS_ADDRESS = "上海市普陀区中山北路3663号";
    private final String jsKey;
    private final String securityCode;
    private final String webKey;
    private final RestTemplate client;
    private volatile Map<String, Object> cachedCampus;

    public CampusMapService(@Value("${amap.js.key:}") String jsKey,
                            @Value("${amap.js.security-code:}") String securityCode,
                            @Value("${amap.web.key:}") String webKey) {
        this.jsKey = jsKey;
        this.securityCode = securityCode;
        this.webKey = webKey;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(8000);
        this.client = new RestTemplate(factory);
    }

    public Map<String, Object> publicConfig() {
        return Map.of("jsKey", jsKey, "configured", !jsKey.isBlank() && !securityCode.isBlank(),
                "campusName", CAMPUS_NAME, "campusAddress", CAMPUS_ADDRESS);
    }

    public synchronized Map<String, Object> campus() {
        if (cachedCampus != null) return cachedCampus;
        if (webKey.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "请配置 AMAP_WEB_KEY 后重启服务");
        try {
            URI uri = UriComponentsBuilder.fromUriString("https://restapi.amap.com/v3/geocode/geo")
                    .queryParam("key", webKey).queryParam("address", CAMPUS_ADDRESS)
                    .queryParam("city", "上海市").build().encode().toUri();
            var root = new ObjectMapper().readTree(client.getForObject(uri, String.class));
            if (!"1".equals(root.path("status").asText()) || root.path("geocodes").isEmpty()) {
                throw new IllegalStateException("Geocoding rejected");
            }
            var result = root.path("geocodes").get(0);
            if (!result.path("adcode").asText().startsWith("3101")) throw new IllegalStateException("Unexpected city");
            String[] location = result.path("location").asText().split(",");
            double longitude = Double.parseDouble(location[0]);
            double latitude = Double.parseDouble(location[1]);
            cachedCampus = Map.of("name", CAMPUS_NAME, "address", CAMPUS_ADDRESS,
                    "longitude", longitude, "latitude", latitude, "coordinateSystem", "GCJ-02");
            return cachedCampus;
        } catch (Exception error) {
            // Do not expose the upstream URL, which contains a private Web service key.
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "校园定位失败，请检查高德 Web服务 Key、权限和网络");
        }
    }

    public record Spot(String name, Double longitude, Double latitude, boolean resolved) {}
    private volatile List<Spot> cachedSpots;
    @Value("${amap.spots.tianjiabing:}") private String tianjiabing = "";
    @Value("${amap.spots.dorm16:}") private String dorm16 = "";
    @Value("${amap.spots.xiayudao:}") private String xiayudao = "";

    public synchronized List<Spot> spots() {
        if (cachedSpots != null) return cachedSpots;
        var center = campus();
        List<Spot> result = new ArrayList<>();
        result.add(findSpot("田家炳教育书院", "田家炳", tianjiabing, center));
        result.add(findSpot("16宿舍", "16", dorm16, center));
        result.add(findSpot("夏雨岛", "夏雨岛", xiayudao, center));
        if (result.stream().allMatch(Spot::resolved)) cachedSpots = List.copyOf(result);
        return result;
    }

    private Spot findSpot(String name, String keyword, String override, Map<String, Object> center) {
        double lng = ((Number) center.get("longitude")).doubleValue();
        double lat = ((Number) center.get("latitude")).doubleValue();
        try {
            if (override != null && !override.isBlank()) {
                String[] coordinates = override.split(",");
                double x = Double.parseDouble(coordinates[0]), y = Double.parseDouble(coordinates[1]);
                if (Math.abs(x - lng) < 0.02 && Math.abs(y - lat) < 0.02) return new Spot(name, x, y, true);
                return new Spot(name, null, null, false);
            }
            var builder = UriComponentsBuilder.fromUriString(keyword.equals("16")
                    ? "https://restapi.amap.com/v3/place/text" : "https://restapi.amap.com/v3/place/around")
                .queryParam("key", webKey).queryParam("offset", 25);
            if (keyword.equals("16")) builder.queryParam("keywords", "华东师范大学第十六宿舍").queryParam("city", "上海市").queryParam("citylimit", "true");
            else builder.queryParam("location", lng + "," + lat).queryParam("keywords", keyword)
                .queryParam("radius", 1500).queryParam("sortrule", "distance");
            URI uri = builder.build().encode().toUri();
            var root = new ObjectMapper().readTree(client.getForObject(uri, String.class));
            if (!"1".equals(root.path("status").asText())) return new Spot(name, null, null, false);
            for (var poi : root.path("pois")) {
                String title = poi.path("name").asText();
                boolean match = keyword.equals("16") ? (title.contains("16") || title.contains("十六")) && (title.contains("舍") || title.contains("号楼")) : title.contains(keyword);
                if (!match) continue;
                String[] coordinates = poi.path("location").asText().split(",");
                double x = Double.parseDouble(coordinates[0]), y = Double.parseDouble(coordinates[1]);
                if (Math.abs(x - lng) < 0.02 && Math.abs(y - lat) < 0.02) return new Spot(name, x, y, true);
            }
        } catch (Exception ignored) { /* Failed lookups never break the base map or leak keys. */ }
        return new Spot(name, null, null, false);
    }

    public ResponseEntity<byte[]> proxy(String path, String rawQuery) {
        if (securityCode.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "高德安全密钥未配置");
        if (!path.matches("/v[345]/[a-zA-Z0-9_./-]+") || path.contains("..")
                || rawQuery != null && rawQuery.length() > 8192) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "不支持的地图请求");
        }
        String host = path.startsWith("/v4/map/styles") ? "https://webapi.amap.com" : "https://restapi.amap.com";
        String query = rawQuery == null ? "" : rawQuery.replaceAll("(?i)(^|&)jscode=[^&]*", "");
        query += "&jscode=" + java.net.URLEncoder.encode(securityCode, java.nio.charset.StandardCharsets.UTF_8);
        try {
            var upstream = client.getForEntity(URI.create(host + path + "?" + query), byte[].class);
            MediaType contentType = upstream.getHeaders().getContentType();
            return ResponseEntity.status(upstream.getStatusCode()).cacheControl(CacheControl.noStore())
                    .contentType(contentType == null ? MediaType.APPLICATION_OCTET_STREAM : contentType).body(upstream.getBody());
        } catch (Exception error) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "高德地图请求失败，请检查 Key、安全密钥及网络");
        }
    }
}
