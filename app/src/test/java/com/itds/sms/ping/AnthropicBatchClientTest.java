package com.itds.sms.ping;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class AnthropicBatchClientTest {

    @Test
    public void batchRequestItem_serialisesToExpectedJson() throws Exception {
        AnthropicBatchClient.Message msg = new AnthropicBatchClient.Message("user", "Hello, world");
        AnthropicBatchClient.BatchRequestItem item = new AnthropicBatchClient.BatchRequestItem(
                "my-custom-id-1", "claude-opus-4-6", 1024,
                Collections.singletonList(msg));

        JSONObject json = item.toJson();

        assertEquals("my-custom-id-1", json.getString("custom_id"));
        JSONObject params = json.getJSONObject("params");
        assertEquals("claude-opus-4-6", params.getString("model"));
        assertEquals(1024, params.getInt("max_tokens"));
        JSONArray messages = params.getJSONArray("messages");
        assertEquals(1, messages.length());
        assertEquals("user", messages.getJSONObject(0).getString("role"));
        assertEquals("Hello, world", messages.getJSONObject(0).getString("content"));
    }

    @Test
    public void batchBody_containsRequestsArray() throws Exception {
        AnthropicBatchClient.Message msg = new AnthropicBatchClient.Message("user", "Hello, world");
        AnthropicBatchClient.BatchRequestItem item = new AnthropicBatchClient.BatchRequestItem(
                "my-custom-id-1", "claude-opus-4-6", 1024,
                Collections.singletonList(msg));

        List<AnthropicBatchClient.BatchRequestItem> requests = Collections.singletonList(item);

        JSONArray requestsArray = new JSONArray();
        for (AnthropicBatchClient.BatchRequestItem r : requests) {
            requestsArray.put(r.toJson());
        }
        JSONObject body = new JSONObject();
        body.put("requests", requestsArray);

        assertNotNull(body.getJSONArray("requests"));
        assertEquals(1, body.getJSONArray("requests").length());
    }

    @Test
    public void message_serialisesRoleAndContent() throws Exception {
        AnthropicBatchClient.Message msg = new AnthropicBatchClient.Message("user", "Hello, world");
        JSONObject json = msg.toJson();
        assertEquals("user", json.getString("role"));
        assertEquals("Hello, world", json.getString("content"));
    }
}
