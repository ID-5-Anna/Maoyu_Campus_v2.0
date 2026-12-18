package com.campus.cats;

import com.campus.cats.service.CampusMapService;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import java.net.URI;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CampusMapServiceTests {
    @Test
    void configurationNeverReturnsPrivateKeysAndBlankKeysAreHandled() {
        var service = new CampusMapService("public-js-key", "private-security", "private-web-key");
        String config = service.publicConfig().toString();
        assertTrue(config.contains("public-js-key"));
        assertFalse(config.contains("private-security"));
        assertFalse(config.contains("private-web-key"));
        var empty = new CampusMapService("", "", "");
        assertEquals(false, empty.publicConfig().get("configured"));
        assertThrows(ResponseStatusException.class, empty::campus);
        assertThrows(ResponseStatusException.class, () -> empty.proxy("/v3/geocode/geo", ""));
    }

    @Test
    void geocodesShanghaiCampusAndCachesSuccessfulResult() {
        var service = new CampusMapService("js", "security", "web");
        var client = mock(RestTemplate.class);
        ReflectionTestUtils.setField(service, "client", client);
        when(client.getForObject(any(URI.class), eq(String.class))).thenReturn(
            "{\"status\":\"1\",\"geocodes\":[{\"adcode\":\"310107\",\"location\":\"121.4,31.23\"}]}");
        assertEquals(121.4, service.campus().get("longitude"));
        assertEquals("GCJ-02", service.campus().get("coordinateSystem"));
        verify(client, times(1)).getForObject(any(URI.class), eq(String.class));
    }

    @Test
    void proxyRestrictsPathsAndReplacesClientSuppliedSecurityCode() {
        var service = new CampusMapService("js", "server-code", "web");
        var client = mock(RestTemplate.class);
        ReflectionTestUtils.setField(service, "client", client);
        when(client.getForEntity(any(URI.class), eq(byte[].class))).thenReturn(ResponseEntity.ok(new byte[]{1}));
        assertThrows(ResponseStatusException.class, () -> service.proxy("/../admin", ""));
        service.proxy("/v3/log/init", "key=js&jscode=untrusted");
        verify(client).getForEntity(argThat((URI uri) -> uri.getHost().equals("restapi.amap.com")
            && uri.getQuery().contains("jscode=server-code") && !uri.getQuery().contains("untrusted")), eq(byte[].class));
    }
    @Test
    void campusSpotsSupportDormChineseAliasAndRejectWrongCampus() {
        var service = new CampusMapService("js", "security", "web");
        var client = mock(RestTemplate.class);
        ReflectionTestUtils.setField(service, "client", client);
        when(client.getForObject(any(URI.class), eq(String.class))).thenAnswer(invocation -> {
            URI uri = invocation.getArgument(0);
            if (uri.getPath().contains("geocode")) return "{\"status\":\"1\",\"geocodes\":[{\"adcode\":\"310107\",\"location\":\"121.406829,31.227663\"}]}";
            if (uri.getPath().endsWith("text")) return "{\"status\":\"1\",\"pois\":[{\"name\":\"闵行十六宿舍\",\"location\":\"121.46,31.02\"},{\"name\":\"华东师范大学第十六宿舍(东门)\",\"location\":\"121.405919,31.224532\"}]}";
            return "{\"status\":\"1\",\"pois\":[{\"name\":\"田家炳教育书院\",\"location\":\"121.406,31.228\"},{\"name\":\"夏雨岛\",\"location\":\"121.407,31.229\"}]}";
        });
        var spots = service.spots();
        assertEquals(3, spots.size());
        assertTrue(spots.stream().allMatch(CampusMapService.Spot::resolved));
        assertEquals(121.405919, spots.get(1).longitude());
        assertEquals(spots, service.spots());
        verify(client, times(4)).getForObject(any(URI.class), eq(String.class));
    }

}
