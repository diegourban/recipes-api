package com.diegourban.recipes.application;

import java.util.List;

/** One page of results, the request it answers, and how many results there are in total. */
public record Page<T>(List<T> content, PageRequest request, long totalElements) {

  public Page {
    content = List.copyOf(content);
  }

  public int page() {
    return request.page();
  }

  public int size() {
    return request.size();
  }

  public int totalPages() {
    return (int) ((totalElements + size() - 1) / size());
  }
}
