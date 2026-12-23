package com.airesume.service.rag;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class DocSplitter {
    public List<String> split(String text, int size, int overlap) {
        if (text == null || text.isBlank()) {
            return Collections.emptyList();
        }
        if (size <= 0 || overlap < 0 || overlap >= size) {
            throw new IllegalArgumentException("参数非法: size必须>0, overlap必须>=0且<size");
        }
        if (overlap > size / 2) {
            throw new IllegalArgumentException("overlap 不能超过 size 的一半，当前 overlap=" + overlap + ", size=" + size);
        }

        List<String> out = new ArrayList<>();
        int len = text.length();
        for (int i = 0; i < len; i += size - overlap) {
            int end = Math.min(i + size, len);
            out.add(text.substring(i, end));
            if (end == len) break;
        }
        return out;
    }
}