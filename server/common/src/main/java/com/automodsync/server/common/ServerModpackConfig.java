package com.automodsync.server.common;

import java.util.ArrayList;
import java.util.List;

public class ServerModpackConfig {
    public String packId = "default-pack";
    public String requiredPackVersion = "1.0.0";
    public String manifestUrl = "";
    public String trustedPublicKey = "";
    public List<String> requiredModIds = new ArrayList<>();
    public List<String> optionalModIds = new ArrayList<>();
}
