# ArchUnit: reglas de arquitectura que se verifican solas

> Laboratorio práctico para **desarrolladores en camino a ser arquitectos**: convertir una decisión de diseño en un test que falla cuando alguien la incumple.

Un desarrollador escribe código que cumple las reglas. Un arquitecto, además, decide cuáles son esas reglas, explica por qué existen y se asegura de que se sigan cumpliendo cuando no está mirando.

## El problema de negocio

Imagina una empresa con varios equipos trabajando sobre el mismo sistema. Las decisiones de arquitectura están en un documento o en la memoria de quienes llevan más tiempo. Entra gente nueva, aprietan las fechas y el código se aleja de lo acordado sin que nadie lo note.

**Lo que está en juego:** cambios cada vez más lentos y caros, y errores que aparecen en partes del sistema que nadie había tocado.

**La decisión de arquitectura:** **escribir las reglas como tests automáticos**. Si el código incumple una, el test falla, igual que con un error funcional. Estas comprobaciones se conocen como *fitness functions* de arquitectura, y aquí las escribimos con [ArchUnit](https://www.archunit.org/), una librería de Java.

## Qué hace este proyecto

Verifica una sola regla:

> Ninguna clase de `com.empresa.app` debe tener atributos públicos.

**Por qué importa:** si un atributo es público, cualquier clase puede leerlo y modificarlo. Cambiar su tipo o validar su valor obliga a tocar todo el código que lo usa. Mantenerlo privado permite cambiar el interior de una clase sin afectar a las demás.

La regla está en [`SimpleArchTest.java`](src/test/java/com/empresa/app/test/SimpleArchTest.java):

```java
@ArchTest
static final ArchRule fields_should_not_be_public =
    fields()
        .should()
        .notBePublic()
        .because("los atributos no deben ser públicos para mantener el encapsulamiento");
```

El `because` guarda el motivo de la decisión y aparece en el mensaje de error, así que quien rompe la regla también ve por qué existe.

| Archivo | Papel |
|---|---|
| [`Persona.java`](src/main/java/com/empresa/app/Persona.java) | Clase que se analiza. Sus atributos son privados, así que cumple la regla. |
| [`SimpleArchTest.java`](src/test/java/com/empresa/app/test/SimpleArchTest.java) | La regla de arquitectura. |
| [`pom.xml`](pom.xml) | Dependencias: ArchUnit 1.4.1 y JUnit 5. |

## Cómo ejecutarlo

Necesitas Java 17 o superior y Maven.

```bash
git clone https://github.com/rafareyesarq/archunit-arquitectura-lab.git
cd archunit-arquitectura-lab
mvn test
```

El resultado esperado es `BUILD SUCCESS`, con un test ejecutado.

## Rompe la regla

1. En `Persona.java`, cambia `private String nombre;` por `public String nombre;`.
2. Ejecuta `mvn test` otra vez.

El test falla e indica qué regla se incumplió, por qué existe y dónde está el problema:

```text
Architecture Violation [Priority: MEDIUM] - Rule 'fields should not be public, because
los atributos no deben ser públicos para mantener el encapsulamiento' was violated (1 times):
Field <com.empresa.app.Persona.nombre> has modifier PUBLIC in (Persona.java:0)
```

3. Deshaz el cambio y comprueba que el test vuelve a pasar.

## La mirada del arquitecto

| Decisión | Ganas | Pierdes |
|---|---|---|
| Regla como test automático | Se comprueba en cada ejecución y el error explica el motivo | Hay que mantenerla cuando la arquitectura evoluciona |
| Regla solo en un documento | Es rápida de escribir y admite matices | Nadie se entera cuando se incumple |
| Revisión manual del código | Detecta problemas de criterio que un test no ve | Depende de quién revise y del tiempo que tenga |

No son excluyentes: automatiza lo que se pueda comprobar en el código y reserva la revisión humana para lo que exige criterio.

## Ejercicios: de desarrollador a arquitecto

Cada ejercicio propone una decisión de mayor alcance que la anterior. Añade las reglas a `SimpleArchTest.java` y provoca siempre un fallo: una regla que nunca has visto fallar puede no estar comprobando nada.

### 1. Cuestiona la regla

Agrega `public static final int MAX = 1;` a `Persona`. El test falla, aunque una constante pública no rompe el encapsulamiento. Afina la regla:

```java
fields()
    .that().areNotStatic().or().areNotFinal()
    .should().notBePublic()
    .because("el estado de un objeto no debe exponerse, pero una constante sí puede ser pública");
```

**Para pensar:** ¿cuándo conviene una regla estricta y simple, y cuándo una con excepciones?

### 2. Protege el dominio de los frameworks

```java
noClasses()
    .that().resideInAPackage("com.empresa.app..")
    .should().dependOnClassesThat()
    .resideInAnyPackage("org.springframework..", "jakarta.persistence..")
    .because("el dominio debe poder evolucionar sin depender de un framework");
```

Requiere `import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;`.

Este proyecto no usa Spring ni JPA, así que la regla pasa desde el principio. Para verla fallar, agrega una de esas dependencias al `pom.xml` y úsala en `Persona`.

**Para pensar:** ¿qué ganas al aislar el dominio y qué código adicional te cuesta? ¿Vale la pena en un CRUD pequeño?

### 3. Define las capas

Crea los paquetes `dominio`, `aplicacion` e `infraestructura` dentro de `com.empresa.app`, con al menos una clase en cada uno. ArchUnit falla si una capa está vacía.

```java
layeredArchitecture()
    .consideringOnlyDependenciesInLayers()
    .layer("Dominio").definedBy("com.empresa.app.dominio..")
    .layer("Aplicacion").definedBy("com.empresa.app.aplicacion..")
    .layer("Infraestructura").definedBy("com.empresa.app.infraestructura..")
    .whereLayer("Infraestructura").mayNotBeAccessedByAnyLayer()
    .whereLayer("Aplicacion").mayOnlyBeAccessedByLayers("Infraestructura")
    .whereLayer("Dominio").mayOnlyBeAccessedByLayers("Aplicacion", "Infraestructura");
```

Requiere `import static com.tngtech.archunit.library.Architectures.layeredArchitecture;`.

Para verla fallar, haz que una clase de `dominio` use una de `infraestructura`.

**Para pensar:** ¿qué problema concreto de tu sistema resuelven estas capas? Si no encuentras ninguno, quizá no las necesitas.

### 4. Documenta una decisión

Elige una regla de un proyecto real y escribe un ADR (*Architecture Decision Record*) breve con el contexto, la decisión, las alternativas descartadas y las consecuencias. Después, si se puede comprobar en el código, conviértela en un test.

## Qué no resuelve ArchUnit

ArchUnit analiza la estructura del código Java compilado: dependencias, paquetes, nombres, modificadores y anotaciones. No indica si la arquitectura es la adecuada para el negocio, ni mide rendimiento, disponibilidad o seguridad en ejecución. Elegir buenas reglas sigue siendo trabajo de las personas.

## Para seguir aprendiendo

- [Guía de usuario de ArchUnit](https://www.archunit.org/userguide/html/000_Index.html)
- [Ejemplos oficiales de ArchUnit](https://github.com/TNG/ArchUnit-Examples)
- [Architecture Decision Records](https://adr.github.io/)
- *Building Evolutionary Architectures*, de Neal Ford, Rebecca Parsons y Patrick Kua, el libro que popularizó las *fitness functions*

---

Este laboratorio complementa la **[Ruta: de programador a arquitecto](https://github.com/rafareyesarq/ruta-de-programador-a-arquitecto)**.

Publicado bajo licencia [MIT](LICENSE).
