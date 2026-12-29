package com.jobsearch.service;

import com.jobsearch.web.dto.response.AutocompleteSuggestion;
import java.io.IOException;
import java.util.List;
public interface AutocompleteService { List<AutocompleteSuggestion> getSuggestions(String prefix, int size) throws IOException; }
