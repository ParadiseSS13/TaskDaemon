package me.aa07.paradise.taskdaemon.core.models.xf;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class GetUserModel {
    @SerializedName("user")
    public InnerUser user;

    public class InnerUser {
        @SerializedName("user_group_id")
        public int primaryGroup;
        @SerializedName("secondary_group_ids")
        public List<Integer> secondaryGroups;
    }

}
