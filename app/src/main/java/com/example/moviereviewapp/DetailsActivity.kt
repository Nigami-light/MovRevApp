package com.example.moviereviewapp

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.moviereviewapp.adapters.ReviewAdapter
import com.example.moviereviewapp.databinding.ActivityDetailsBinding
import android.widget.Toast
import com.example.moviereviewapp.models.Review
import com.example.moviereviewapp.databinding.DialogAddReviewBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class DetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailsBinding
    private val reviewList = mutableListOf<Review>()
    private lateinit var reviewAdapter: ReviewAdapter
    private var movieId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        movieId = intent.getStringExtra("MOVIE_ID")
        val movieTitle = intent.getStringExtra("MOVIE_TITLE")
        val movieDescription = intent.getStringExtra("MOVIE_DESCRIPTION")
        val movieRating = intent.getFloatExtra("MOVIE_RATING", 0.0f)
        val movieYear = intent.getIntExtra("MOVIE_YEAR", 0)

        // Отображение деталей фильма
        binding.tvDetailTitle.text = "$movieTitle ($movieYear)"
        binding.tvDetailRating.text = String.format("Средний рейтинг: %.1f", movieRating)
        binding.tvDetailDescription.text = movieDescription

        setupRecyclerView()
        movieId?.let { loadReviewsFromFirebase(it) }
        setupAddReviewButton()
    }

    private fun setupAddReviewButton() {
        binding.btnAddReview.setOnClickListener {
            showAddReviewDialog()
        }
    }

    private fun showAddReviewDialog() {
        val dialogBinding = DialogAddReviewBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Добавить отзыв")
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnSubmitReview.setOnClickListener {
            val author = dialogBinding.etReviewAuthor.text.toString().trim()
            val text = dialogBinding.etReviewText.text.toString().trim()
            val rating = dialogBinding.ratingBarReview.rating

            if (author.isEmpty() || text.isEmpty()) {
                Toast.makeText(this, "Пожалуйста, заполните имя и текст отзыва", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val newReview = Review(
                movieId = movieId,
                author = author,
                rating = rating,
                text = text
            )

            saveReviewToFirebase(newReview)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun saveReviewToFirebase(review: Review) {
        val database = FirebaseDatabase.getInstance()
        // Путь: reviews/{movieId}
        val reviewsRef = database.getReference("reviews").child(review.movieId ?: return)

        reviewsRef.push().setValue(review)
            .addOnSuccessListener {
                Toast.makeText(this, "Отзыв успешно добавлен!", Toast.LENGTH_SHORT).show()
                // Пересчет среднего рейтинга
                updateMovieRating(review.movieId!!)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Ошибка при добавлении отзыва: ${it.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun updateMovieRating(movieId: String) {
        val database = FirebaseDatabase.getInstance()
        val reviewsRef = database.getReference("reviews").child(movieId)
        val movieRef = database.getReference("movies").child(movieId)

        reviewsRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var totalRating = 0.0
                var reviewCount = 0

                for (reviewSnapshot in snapshot.children) {
                    val review = reviewSnapshot.getValue(Review::class.java)
                    review?.let {
                        totalRating += it.rating
                        reviewCount++
                    }
                }

                val newAverageRating = if (reviewCount > 0) (totalRating / reviewCount).toFloat() else 0.0f

                // Обновление среднего рейтинга фильма
                movieRef.child("averageRating").setValue(newAverageRating)
                    .addOnSuccessListener {
                        // Обновление UI
                        binding.tvDetailRating.text = String.format("Средний рейтинг: %.1f", newAverageRating)
                        Toast.makeText(this@DetailsActivity, "Рейтинг обновлен: %.1f".format(newAverageRating), Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this@DetailsActivity, "Ошибка обновления рейтинга: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
            }

            override fun onCancelled(error: DatabaseError) {
                // Обработка ошибки
            }
        })
    }

    private fun setupRecyclerView() {
        reviewAdapter = ReviewAdapter(reviewList)
        binding.rvReviews.apply {
            layoutManager = LinearLayoutManager(this@DetailsActivity)
            adapter = reviewAdapter
        }
    }

    private fun loadReviewsFromFirebase(movieId: String) {
        binding.progressBarReviews.visibility = View.VISIBLE
        val database = FirebaseDatabase.getInstance()
        // Предполагаем, что рецензии хранятся по пути "reviews/{movieId}"
        val reviewsRef = database.getReference("reviews").child(movieId)

        reviewsRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                reviewList.clear()
                for (reviewSnapshot in snapshot.children) {
                    val review = reviewSnapshot.getValue(Review::class.java)
                    review?.let {
                        // Устанавливаем ID из ключа Firebase
                        it.copy(id = reviewSnapshot.key, movieId = movieId, rating = it.rating)?.let { reviewWithId ->
                            reviewList.add(reviewWithId)
                        }
                    }
                }
                reviewAdapter.notifyDataSetChanged()
                binding.progressBarReviews.visibility = View.GONE
            }

            override fun onCancelled(error: DatabaseError) {
                // Обработка ошибки
                binding.progressBarReviews.visibility = View.GONE
            }
        })
    }
}
