package com.hrmanagement.controller;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.client.RestClient;

@Controller
@RequestMapping("/locations")
public class LocationController extends ModuleController {

    public LocationController(RestClient client) {
        super(
                client,
                "locations",
                "Locations",
                "Shravani",
                "locationId",
                "streetAddress,postalCode,city,stateProvince,countryId",
                "departments",
                "locationId",
                "locationId"
        );
    }
}