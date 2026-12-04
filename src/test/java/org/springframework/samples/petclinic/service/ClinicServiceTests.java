/*
 * Copyright 2002-2022 the original author or authors.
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
package org.springframework.samples.petclinic.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Collection;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.samples.petclinic.model.Owner;
import org.springframework.samples.petclinic.model.Pet;
import org.springframework.samples.petclinic.model.PetType;
import org.springframework.samples.petclinic.model.Vet;
import org.springframework.samples.petclinic.model.Visit;
import org.springframework.samples.petclinic.util.EntityUtils;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
class ClinicServiceTests {

    @Autowired
    private ClinicService clinicService;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void shouldFindOwnersByLastName() {
        Collection<Owner> owners = this.clinicService.findOwnerByLastName("Dav");
        assertThat(owners).hasSize(2);

        owners = this.clinicService.findOwnerByLastName("Daviss");
        assertThat(owners).isEmpty();
    }

    @Test
    void shouldFindSingleOwnerWithPet() {
        Owner owner = this.clinicService.findOwnerById(1);
        assertThat(owner.getLastName()).startsWith("Franklin");
        assertThat(owner.getPets()).hasSize(1);
        assertThat(owner.getPets().get(0).getType()).isNotNull();
        assertThat(owner.getPets().get(0).getType().getName()).isEqualTo("cat");
    }

    @Test
    public void shouldInsertOwner() {
        Collection<Owner> owners = this.clinicService.findOwnerByLastName("Schultz");
        int found = owners.size();

        Owner owner = new Owner();
        owner.setFirstName("Sam");
        owner.setLastName("Schultz");
        owner.setAddress("4, Evans Street");
        owner.setCity("Wollongong");
        owner.setTelephone("4444444444");
        this.clinicService.saveOwner(owner);
        assertThat(owner.getId().longValue()).isNotZero();

        owners = this.clinicService.findOwnerByLastName("Schultz");
        assertThat(owners).hasSize(found + 1);
        assertThat(clinicService.findOwnerById(owner.getId()).getPets()).isEmpty();
    }

    @Test
    void shouldUpdateOwner() {
        Owner owner = this.clinicService.findOwnerById(2);
        String oldLastName = owner.getLastName();
        String newLastName = oldLastName + "X";

        owner.setLastName(newLastName);
        this.clinicService.saveOwner(owner);

        // retrieving new name from database
        owner = this.clinicService.findOwnerById(2);
        assertThat(owner.getLastName()).isEqualTo(newLastName);
        assertThat(owner.getPets()).isNotEmpty();
        owner.setLastName(oldLastName);
        clinicService.saveOwner(owner);
    }

    @Test
    void shouldNotOverwriteSeparatelyCommittedPetEditWhenSavingOwner() {
        Owner staleOwner = clinicService.findOwnerById(1);
        Pet pet = clinicService.findPetById(staleOwner.getPets().getFirst().getId());
        String originalCity = staleOwner.getCity();
        String originalName = pet.getName();

        try {
            pet.setName("Renamed pet");
            clinicService.savePet(pet);
            assertThat(staleOwner.getPets().getFirst().getName()).isEqualTo(originalName);

            staleOwner.setCity("Updated city");
            clinicService.saveOwner(staleOwner);

            Owner reloaded = clinicService.findOwnerById(staleOwner.getId());
            assertThat(reloaded.getCity()).isEqualTo("Updated city");
            assertThat(reloaded.getPets().getFirst().getName()).isEqualTo("Renamed pet");
        } finally {
            Owner reloaded = clinicService.findOwnerById(staleOwner.getId());
            reloaded.setCity(originalCity);
            clinicService.saveOwner(reloaded);
            Pet reloadedPet = clinicService.findPetById(pet.getId());
            reloadedPet.setName(originalName);
            clinicService.savePet(reloadedPet);
        }
    }

    @Test
    void shouldFindPetWithCorrectId() {
        Pet pet7 = this.clinicService.findPetById(7);
        assertThat(pet7.getName()).startsWith("Samantha");
        assertThat(pet7.getOwner().getFirstName()).isEqualTo("Jean");

    }

    @Test
    void shouldFindAllPetTypes() {
        Collection<PetType> petTypes = this.clinicService.findPetTypes();

        PetType petType1 = EntityUtils.getById(petTypes, PetType.class, 1);
        assertThat(petType1.getName()).isEqualTo("cat");
        PetType petType4 = EntityUtils.getById(petTypes, PetType.class, 4);
        assertThat(petType4.getName()).isEqualTo("snake");
    }

    @Test
    public void shouldInsertPetIntoDatabaseAndGenerateId() {
        Owner owner6 = this.clinicService.findOwnerById(6);
        int found = owner6.getPets().size();

        Pet pet = new Pet();
        pet.setName("bowser");
        Collection<PetType> types = this.clinicService.findPetTypes();
        pet.setType(EntityUtils.getById(types, PetType.class, 2));
        pet.setBirthDate(LocalDate.now());
        owner6.addPet(pet);
        assertThat(owner6.getPets()).hasSize(found + 1);

        this.clinicService.savePet(pet);

        owner6 = this.clinicService.findOwnerById(6);
        assertThat(owner6.getPets()).hasSize(found + 1);
        // checks that id has been generated
        assertThat(pet.getId()).isNotNull();
        assertThat(clinicService.findPetById(pet.getId()).getOwner().getId()).isEqualTo(6);
    }

    @Test
    public void shouldUpdatePetName() throws Exception {
        Pet pet7 = this.clinicService.findPetById(7);
        String oldName = pet7.getName();

        String newName = oldName + "X";
        pet7.setName(newName);
        this.clinicService.savePet(pet7);

        pet7 = this.clinicService.findPetById(7);
        assertThat(pet7.getName()).isEqualTo(newName);
        pet7.setName(oldName);
        clinicService.savePet(pet7);
    }

    @Test
    void shouldFindVets() {
        Collection<Vet> vets = this.clinicService.findVets();

        assertThat(vets).extracting(Vet::getId).containsExactly(1, 3, 6, 2, 4, 5);
        assertThat(cacheManager.getCache("vets")).isNotNull();
        assertThat(clinicService.findVets()).isSameAs(vets);
        Vet vet = EntityUtils.getById(vets, Vet.class, 3);
        assertThat(vet.getLastName()).isEqualTo("Douglas");
        assertThat(vet.getNrOfSpecialties()).isEqualTo(2);
        assertThat(vet.getSpecialties().get(0).getName()).isEqualTo("dentistry");
        assertThat(vet.getSpecialties().get(1).getName()).isEqualTo("surgery");
    }

    @Test
    public void shouldAddNewVisitForPet() {
        Pet pet7 = this.clinicService.findPetById(7);
        int found = pet7.getVisits().size();
        Visit visit = new Visit();
        visit.setDate(LocalDate.of(2024, 1, 2));
        pet7.addVisit(visit);
        visit.setDescription("test");
        this.clinicService.saveVisit(visit);

        pet7 = this.clinicService.findPetById(7);
        assertThat(pet7.getVisits()).hasSize(found + 1);
        assertThat(visit.getId()).isNotNull();
        assertThat(pet7.getVisits().getFirst().getId()).isEqualTo(visit.getId());
        jdbc.update("delete from visits where id = ?", visit.getId());
    }

    @Test
    void shouldReadLegacyVisitsWithoutDatesLast() {
        jdbc.update("insert into visits(pet_id, description) values (7, 'Legacy visit without a date')");
        try {
            assertThat(clinicService.findOwnerById(6).getPets()).isNotEmpty();
            assertThat(clinicService.findPetById(7).getVisits().getLast().getDate()).isNull();
        } finally {
            jdbc.update("delete from visits where description = 'Legacy visit without a date'");
        }
    }

    @Test
    void shouldFindVisitsByPetId() throws Exception {
        Collection<Visit> visits = this.clinicService.findVisitsByPetId(7);
        assertThat(visits).hasSize(2);
        Visit[] visitArr = visits.toArray(new Visit[visits.size()]);
        assertThat(visitArr[0].getPet()).isNotNull();
        assertThat(visitArr[0].getDate()).isNotNull();
        assertThat(visitArr[0].getPet().getId()).isEqualTo(7);
    }


}
