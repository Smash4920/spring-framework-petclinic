/*
 * Copyright 2002-2016 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.web;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:clinic-rendering")
@AutoConfigureMockMvc
class ClinicRenderingTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void templatesAndAssetsUseTheServletContextPath() throws Exception {
        mvc.perform(get("/clinic/").contextPath("/clinic"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("href=\"/clinic/owners/find\"")))
            .andExpect(content().string(containsString("src=\"/clinic/resources/images/pets.png\"")));
        mvc.perform(get("/clinic/resources/css/petclinic.css").contextPath("/clinic"))
            .andExpect(status().isOk());
        mvc.perform(get("/clinic/owners/1/pets/new").contextPath("/clinic"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("src=\"/clinic/webjars/flatpickr/4.6.13/dist/flatpickr.js\"")));
        mvc.perform(get("/clinic/owners/6/pets/7/visits/new").contextPath("/clinic"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("src=\"/clinic/resources/js/date-picker.js\"")))
            .andExpect(content().string(containsString("Previous Visits")));
        mvc.perform(get("/clinic/webjars/flatpickr/4.6.13/dist/flatpickr.js").contextPath("/clinic"))
            .andExpect(status().isOk());
    }

    @Test
    void errorsKeepSubmittedValuesAndEscapeText() throws Exception {
        mvc.perform(post("/clinic/owners/1/pets/new").contextPath("/clinic")
                .param("name", "<pet>").param("birthDate", "not-a-date").param("type", "cat"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("value=\"&lt;pet&gt;\"")))
            .andExpect(content().string(containsString("value=\"not-a-date\"")))
            .andExpect(content().string(containsString("invalid date")))
            .andExpect(content().string(containsString("value=\"cat\" selected")));
    }

    @Test
    void blankAndMissingVisitDatesDoNotSaveVisits() throws Exception {
        mvc.perform(post("/owners/6/pets/7/visits/new").param("date", "").param("description", "Blank date"))
            .andExpect(status().isOk())
            .andExpect(model().attributeHasFieldErrors("visit", "date"))
            .andExpect(content().string(containsString("is required")));
        mvc.perform(post("/owners/6/pets/7/visits/new").param("description", "Missing date"))
            .andExpect(status().isOk())
            .andExpect(model().attributeHasFieldErrors("visit", "date"));
        mvc.perform(get("/owners/6/pets/7/visits"))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString("Blank date"))))
            .andExpect(content().string(not(containsString("Missing date"))));
    }

    @Test
    void invalidVisitDateRetainsTypedTextWithoutSaving() throws Exception {
        mvc.perform(post("/clinic/owners/6/pets/7/visits/new").contextPath("/clinic")
                .param("date", "not-a-date").param("description", "Invalid date visit"))
            .andExpect(status().isOk())
            .andExpect(model().attributeHasFieldErrorCode("visit", "date", "typeMismatch"))
            .andExpect(content().string(containsString("value=\"not-a-date\"")))
            .andExpect(content().string(containsString("invalid date")))
            .andExpect(content().string(containsString("value=\"Invalid date visit\"")));
        mvc.perform(get("/clinic/owners/6/pets/7/visits").contextPath("/clinic"))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString("Invalid date visit"))));
    }

    @Test
    void visitListAndOwnerDetailsRenderPreviouslyStoredNullDates() throws Exception {
        jdbc.update("insert into visits(pet_id, description) values (7, 'Legacy visit without a date')");
        try {
            mvc.perform(get("/owners/6/pets/7/visits"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Visits for Samantha")))
                .andExpect(content().string(containsString("Legacy visit without a date")));
            mvc.perform(get("/owners/6"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Legacy visit without a date")));
        } finally {
            jdbc.update("delete from visits where description = 'Legacy visit without a date'");
        }
    }

    @Test
    void mismatchedOwnerAndPetDoNotRenderOrWriteRecords() throws Exception {
        mvc.perform(get("/owners/1/pets/7/edit")).andExpect(status().isNotFound());
        mvc.perform(post("/owners/1/pets/7/visits/new")
                .param("date", "2020-02-03").param("description", "Wrong owner"))
            .andExpect(status().isNotFound());
    }

    @Test
    void packagedVetsContractsMatchTheLegacyFixtures() throws Exception {
        mvc.perform(get("/vets.json"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(content().json(fixture("vets.json"), JsonCompareMode.STRICT));
        mvc.perform(get("/vets.xml"))
            .andExpect(status().isOk())
            .andExpect(content().contentType("application/xml;charset=UTF-8"))
            .andExpect(content().string(fixture("vets.xml")));
    }

    private static String fixture(String name) throws Exception {
        return new ClassPathResource("contracts/" + name).getContentAsString(StandardCharsets.UTF_8).stripTrailing();
    }

}
