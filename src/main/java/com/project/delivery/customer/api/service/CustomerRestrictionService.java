package com.project.delivery.customer.api.service;

import com.project.delivery.customer.api.model.BanCustomerCommand;
import com.project.delivery.customer.api.model.CustomerRestrictionResult;
import com.project.delivery.customer.api.model.RestoreCustomerCommand;
import com.project.delivery.customer.api.model.SuspendCustomerCommand;

public interface CustomerRestrictionService {

    CustomerRestrictionResult suspend(SuspendCustomerCommand command);

    CustomerRestrictionResult ban(BanCustomerCommand command);

    CustomerRestrictionResult restore(RestoreCustomerCommand command);
}
