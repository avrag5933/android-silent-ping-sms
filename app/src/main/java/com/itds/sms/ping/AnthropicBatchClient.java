package com.itds.sms.ping;

import android.os.AsyncTask;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

public class AnthropicBatchClient {

    private static final String BATCH_ENDPOINT = "https://api.anthropic.com/v1/messages/batches";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    public interface Callback {
        void onSuccess(String responseBody);
        void onFailure(Exception e);
    }

    public static class Message {
        public final String role;
        public final String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }

        JSONObject toJson() throws JSONException {
            JSONObject obj = new JSONObject();
            obj.put("role", role);
            obj.put("content", content);
            return obj;
        }
    }

    public static class BatchRequestItem {
        public final String customId;
        public final String model;
        public final int maxTokens;
        public final List<Message> messages;

        public BatchRequestItem(String customId, String model, int maxTokens, List<Message> messages) {
            this.customId = customId;
            this.model = model;
            this.maxTokens = maxTokens;
            this.messages = messages;
        }

        JSONObject toJson() throws JSONException {
            JSONArray messagesArray = new JSONArray();
            for (Message m : messages) {
                messagesArray.put(m.toJson());
            }

            JSONObject params = new JSONObject();
            params.put("model", model);
            params.put("max_tokens", maxTokens);
            params.put("messages", messagesArray);

            JSONObject item = new JSONObject();
            item.put("custom_id", customId);
            item.put("params", params);
            return item;
        }
    }

    private final String apiKey;

    public AnthropicBatchClient(String apiKey) {
        this.apiKey = apiKey;
    }

    public void sendBatch(List<BatchRequestItem> requests, Callback callback) {
        new SendBatchTask(apiKey, callback).execute(requests);
    }

    private static class SendBatchTask extends AsyncTask<List<BatchRequestItem>, Void, Object> {
        private final String apiKey;
        private final Callback callback;

        SendBatchTask(String apiKey, Callback callback) {
            this.apiKey = apiKey;
            this.callback = callback;
        }

        @Override
        @SafeVarargs
        protected final Object doInBackground(List<BatchRequestItem>... args) {
            try {
                return post(apiKey, args[0]);
            } catch (Exception e) {
                return e;
            }
        }

        @Override
        protected void onPostExecute(Object result) {
            if (result instanceof Exception) {
                callback.onFailure((Exception) result);
            } else {
                callback.onSuccess((String) result);
            }
        }
    }

    static String post(String apiKey, List<BatchRequestItem> requests) throws IOException, JSONException {
        JSONArray requestsArray = new JSONArray();
        for (BatchRequestItem item : requests) {
            requestsArray.put(item.toJson());
        }

        JSONObject body = new JSONObject();
        body.put("requests", requestsArray);
        byte[] bodyBytes = body.toString().getBytes("UTF-8");

        URL url = new URL(BATCH_ENDPOINT);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        try {
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("anthropic-version", ANTHROPIC_VERSION);
            conn.setRequestProperty("X-Api-Key", apiKey);
            conn.setDoOutput(true);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(bodyBytes);
            }

            int status = conn.getResponseCode();
            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    status >= 400 ? conn.getErrorStream() : conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }
}
