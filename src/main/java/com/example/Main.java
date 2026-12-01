package com.example;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.validation.ConstraintViolationException;

public class Main {
    public static void main(String[] args) {
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("libraryPU");

        try {
            // 1. CREATE: створення автора та пов'язаних книг
            Long authorId = createData(emf);

            // 2. READ: завантаження автора разом із книгами (JOIN FETCH)
            readData(emf, authorId);

            // 3. UPDATE: оновлення імені автора
            updateData(emf, authorId, "Тарас Григорович Шевченко");

            // 4. VALIDATION: спроба зберегти невалідні дані
            demonstrateValidation(emf);

            // 5. DELETE: видалення автора (та каскадно його книг)
            deleteData(emf, authorId);
        } finally {
            emf.close();
        }
    }

    private static Long createData(EntityManagerFactory emf) {
        EntityManager em = emf.createEntityManager();
        em.getTransaction().begin();

        Author author = new Author("Тарас Шевченко");
        author.addBook(new Book("Кобзар", 1840));
        author.addBook(new Book("Гайдамаки", 1841));

        em.persist(author);
        em.getTransaction().commit();
        em.close();

        System.out.println("[CREATE] Збережено: " + author);
        return author.getId();
    }

    private static void readData(EntityManagerFactory emf, Long authorId) {
        EntityManager em = emf.createEntityManager();
        // JOIN FETCH одразу підвантажує LAZY-колекцію книг одним запитом
        Author author = em.createQuery(
                        "SELECT a FROM Author a LEFT JOIN FETCH a.books WHERE a.id = :id", Author.class)
                .setParameter("id", authorId)
                .getSingleResult();
        em.close();

        System.out.println("[READ] Знайдено: " + author);
        System.out.println("       Книги автора: " + author.getBooks());
    }

    private static void updateData(EntityManagerFactory emf, Long authorId, String newName) {
        EntityManager em = emf.createEntityManager();
        em.getTransaction().begin();

        Author author = em.find(Author.class, authorId);
        author.setName(newName);

        em.getTransaction().commit();
        em.close();

        System.out.println("[UPDATE] Оновлено автора: " + author);
    }

    private static void demonstrateValidation(EntityManagerFactory emf) {
        EntityManager em = emf.createEntityManager();
        System.out.println("\n[VALIDATION] Перевірка некоректних даних:");
        try {
            em.getTransaction().begin();
            Author invalidAuthor = new Author("A"); // занадто коротке ім'я
            invalidAuthor.addBook(new Book("", 1200)); // порожня назва і невалідний рік
            em.persist(invalidAuthor);
            em.getTransaction().commit();
        } catch (ConstraintViolationException e) {
            em.getTransaction().rollback();
            e.getConstraintViolations().forEach(v ->
                    System.out.println(" - Помилка [" + v.getPropertyPath() + "]: " + v.getMessage()));
        } finally {
            em.close();
        }
        System.out.println();
    }

    private static void deleteData(EntityManagerFactory emf, Long authorId) {
        EntityManager em = emf.createEntityManager();
        em.getTransaction().begin();

        Author author = em.find(Author.class, authorId);
        if (author != null) {
            em.remove(author);
        }

        em.getTransaction().commit();
        Long booksCount = em.createQuery("SELECT COUNT(b) FROM Book b", Long.class).getSingleResult();
        em.close();

        System.out.println("[DELETE] Автора видалено. Залишилось книг у БД: " + booksCount);
    }
}