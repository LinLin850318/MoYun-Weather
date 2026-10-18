package com.oplusos.gdxlite.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public abstract class ShaderUtils {
    public static String replaceIncludeFiles(String str) {
        Matcher matcher = Pattern.compile("#include\\s+(<([^>]+)>|\"([^\"]+)\")").matcher(str);
        StringBuffer stringBuffer = new StringBuffer(str.length());
        while (matcher.find()) {
            String group = matcher.group(2);
            String group2 = matcher.group(3);
            if (group == null) {
                group = group2 != null ? group2 : "";
            }
            matcher.appendReplacement(stringBuffer, Matcher.quoteReplacement(FileUtil.internalText(group)));
        }
        matcher.appendTail(stringBuffer);
        return stringBuffer.toString();
    }
}
