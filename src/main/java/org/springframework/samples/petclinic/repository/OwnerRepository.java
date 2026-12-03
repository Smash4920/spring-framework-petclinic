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
package org.springframework.samples.petclinic.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;
import org.springframework.samples.petclinic.model.Owner;

public interface OwnerRepository extends Repository<Owner, Integer> {

    @EntityGraph(type = EntityGraph.EntityGraphType.LOAD, attributePaths = {"pets", "pets.type", "pets.visits"})
    List<Owner> findByLastNameStartingWith(String lastName);

    @EntityGraph(type = EntityGraph.EntityGraphType.LOAD, attributePaths = {"pets", "pets.type", "pets.visits"})
    Owner findById(int id);

    Owner save(Owner owner);
}
