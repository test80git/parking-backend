package ru.parking.dto;

import lombok.Data;
import java.util.List;

@Data
public class PageResponse<T> {
    private List<T> content;
    private int total;
    private int page;
    private int size;

    public int getTotalPages() {
        return (int) Math.ceil((double) total / size);
    }
}