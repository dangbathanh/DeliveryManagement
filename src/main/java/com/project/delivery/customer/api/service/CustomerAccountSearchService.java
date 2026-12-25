package com.project.delivery.customer.api.service;

import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.customer.api.dto.response.CustomerAccountSummaryResponse;

public interface CustomerAccountSearchService {

    PagedData<CustomerAccountSummaryResponse> search(String keyword, AccountStatus status, int page, int size);
}
