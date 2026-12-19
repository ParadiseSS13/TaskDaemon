package me.aa07.paradise.taskdaemon.core.services.xf;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.ArrayList;
import java.util.List;
import me.aa07.paradise.taskdaemon.core.config.sections.XenForoConfig;
import me.aa07.paradise.taskdaemon.core.models.xf.GetUserModel;
import me.aa07.paradise.taskdaemon.core.util.UtilConst;
import org.apache.commons.lang3.tuple.Pair;

public class XfUtil {
    private HttpClient httpClient;
    private XenForoConfig xfConfig;

    public XfUtil(XenForoConfig xfConfig) {
        this.xfConfig = xfConfig;
        httpClient = HttpClient.newHttpClient();
    }

    private Pair<String, Integer> makeXfRequest(String uri, HttpRequestMethod reqType, String bodyContent) throws Exception {
        // Step 1 - Make our base
        Builder request_builder = HttpRequest.newBuilder().uri(new URI(String.format("%s/%s", xfConfig.apiBaseUrl, uri)));

        switch (reqType) {
            case Get:
                request_builder = request_builder.GET();
                break;
            case Post:
                if (bodyContent == null) {
                    request_builder = request_builder.POST(HttpRequest.BodyPublishers.noBody());
                } else {
                    request_builder = request_builder.POST(HttpRequest.BodyPublishers.ofString(bodyContent));
                }
                break;
            default:
                throw new Exception(String.format("Request type %s not supported", reqType.toString()));
        }

        // Generate auth header
        HttpRequest final_request = request_builder.setHeader("Accept", "application/json")
            .setHeader("Content-Type", "application/x-www-form-urlencoded")
            .setHeader("XF-Api-Key", xfConfig.apiKey).build();

        HttpResponse<String> response = httpClient.send(final_request, BodyHandlers.ofString());

        return Pair.of(response.body(), response.statusCode());
    }

    public Pair<Boolean, List<Integer>> getUserSecondaryGroups(int userId) {
        ArrayList<Integer> out_list = new ArrayList<Integer>();
        String request_uri = String.format("users/%s?api_bypass_permissions=true", userId);

        Pair<String, Integer> xf_response = null;

        // Send it off
        try {
            xf_response = makeXfRequest(request_uri, HttpRequestMethod.Get, null);
        } catch (Exception e) {
            e.printStackTrace();
            return Pair.of(false, out_list);
        }

        // Shouldnt ever happen
        if (xf_response == null || xf_response.getRight() != 200) {
            return Pair.of(false, out_list);
        }

        // Try decode
        GetUserModel gum = UtilConst.GSON.fromJson(xf_response.getLeft(), GetUserModel.class);

        if (gum == null) {
            return Pair.of(false, out_list);
        }

        // This one does return true - they could have 0 secondary groups
        if (gum.user.secondaryGroups == null) {
            return Pair.of(true, out_list);
        }

        // If we are here we can decode
        for (int gid : gum.user.secondaryGroups) {
            out_list.add(gid);
        }

        return Pair.of(true, out_list);
    }

    public boolean updateUserSecondaryGroups(int userId, List<Integer> secondaryGroups) {
        ArrayList<String> group_ids_list_str = new ArrayList<String>();

        for (Integer i : secondaryGroups) {
            // I hate PHP array syntax
            group_ids_list_str.add(String.format("secondary_group_ids[]=%s", i.toString()));
        }
        String secondary_groups_str = String.join("&", group_ids_list_str);

        String request_uri = String.format("users/%s?api_bypass_permissions=true", userId);
        Pair<String, Integer> xf_response = null;

        // Send it off
        try {
            xf_response = makeXfRequest(request_uri, HttpRequestMethod.Post, secondary_groups_str);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }

        // Shouldnt ever happen
        if (xf_response == null || xf_response.getRight() != 200) {
            return false;
        }

        return true;
    }
}
