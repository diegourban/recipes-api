# Recipes

A shared collection of recipes that people add, change, remove, and search by diet, servings, ingredients
and instructions.

## Language

**Recipe**:
A way of preparing a meal that someone chose to keep in the collection. Every stored Recipe is a
favourite by definition; there is no separate notion of favouriting. Its name is unique in the
collection, ignoring case.
_Avoid_: Favourite, favourite recipe, dish

**Ingredient**:
Something a Recipe is made with, identified by its name and owned by that Recipe alone. Ingredient names are
unique within one Recipe, ignoring case.
_Avoid_: Item, component, product

**Quantity**:
How much of an Ingredient to use, as optional free text such as "500 g" or "2 large". Never interpreted or converted.
_Avoid_: Amount, measure, unit

**Servings**:
The number of people a Recipe is written for.
_Avoid_: Portions, persons, yield

**Instructions**:
Free text describing how to prepare a Recipe.
_Avoid_: Steps, directions, method, description

**Vegetarian**:
Whether the person who added the Recipe declares it suitable for vegetarians. Declared, not derived from
the Ingredients.
_Avoid_: Veggie, meat-free

## Searching

**Search criteria**:
The optional conditions a search applies together; a Recipe must satisfy all of them. No criteria returns
every Recipe.
_Avoid_: Filter, query

**Included ingredient**:
A search term that at least one of a Recipe's Ingredient names must contain, ignoring case. Several
included ingredients must all be present.
_Avoid_: With ingredient, has ingredient

**Excluded ingredient**:
A search term that none of a Recipe's Ingredient names may contain, ignoring case.
_Avoid_: Without ingredient, not ingredient
