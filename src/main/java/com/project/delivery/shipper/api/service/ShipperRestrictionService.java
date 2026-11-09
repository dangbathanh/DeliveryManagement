package com.project.delivery.shipper.api.service;

import com.project.delivery.shipper.api.model.BanShipperCommand;
import com.project.delivery.shipper.api.model.RestoreShipperCommand;
import com.project.delivery.shipper.api.model.ShipperRestrictionResult;
import com.project.delivery.shipper.api.model.SuspendShipperCommand;

public interface ShipperRestrictionService {

    ShipperRestrictionResult suspend(SuspendShipperCommand command);

    ShipperRestrictionResult ban(BanShipperCommand command);

    ShipperRestrictionResult restore(RestoreShipperCommand command);
}