package com.example.moviereviewapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.moviereviewapp.adapters.MovieAdapter
import com.example.moviereviewapp.databinding.ActivityMainBinding
import android.widget.Toast
import com.example.moviereviewapp.models.Movie
import com.example.moviereviewapp.databinding.DialogAddMovieBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val movieList = mutableListOf<Movie>()
    private lateinit var movieAdapter: MovieAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        loadMoviesFromFirebase()
        setupFab()
    }

    private fun setupFab() {
        binding.fabAddMovie.setOnClickListener {
            showAddMovieDialog()
        }
    }

    private fun showAddMovieDialog() {
        val dialogBinding = DialogAddMovieBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Добавить новый фильм")
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnAdd.setOnClickListener {
            val title = dialogBinding.etMovieTitle.text.toString().trim()
            val description = dialogBinding.etMovieDescription.text.toString().trim()
            val genre = dialogBinding.etMovieGenre.text.toString().trim()
            val yearString = dialogBinding.etMovieYear.text.toString().trim()

            if (title.isEmpty() || description.isEmpty() || genre.isEmpty() || yearString.isEmpty()) {
                Toast.makeText(this, "Пожалуйста, заполните все поля", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val releaseYear = yearString.toIntOrNull()
            if (releaseYear == null) {
                Toast.makeText(this, "Некорректный год выпуска", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val newMovie = Movie(
                title = title,
                description = description,
                genre = genre,
                releaseYear = releaseYear,
                averageRating = 0.0f // Новый фильм начинается с 0.0
            )

            saveMovieToFirebase(newMovie)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun saveMovieToFirebase(movie: Movie) {
        val database = FirebaseDatabase.getInstance()
        val moviesRef = database.getReference("movies")
        // Используем push() для создания уникального ключа
        moviesRef.push().setValue(movie)
            .addOnSuccessListener {
                Toast.makeText(this, "Фильм успешно добавлен!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Ошибка при добавлении фильма: ${it.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun setupRecyclerView() {
        movieAdapter = MovieAdapter(movieList) { movie ->
            // Обработка клика по фильму
            val intent = Intent(this, DetailsActivity::class.java).apply {
                putExtra("MOVIE_ID", movie.id)
                putExtra("MOVIE_TITLE", movie.title)
                putExtra("MOVIE_DESCRIPTION", movie.description)
                putExtra("MOVIE_RATING", movie.averageRating)
                putExtra("MOVIE_YEAR", movie.releaseYear)
            }
            startActivity(intent)
        }
        binding.rvMovies.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = movieAdapter
        }
    }

    private fun loadMoviesFromFirebase() {
        binding.progressBar.visibility = View.VISIBLE
        val database = FirebaseDatabase.getInstance()
        val moviesRef = database.getReference("movies")

        moviesRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                movieList.clear()
                for (movieSnapshot in snapshot.children) {
                    val movie = movieSnapshot.getValue(Movie::class.java)
                    movie?.let {
                        // Устанавливаем ID из ключа Firebase
                        it.copy(id = movieSnapshot.key, averageRating = it.averageRating)?.let { movieWithId ->
                            movieList.add(movieWithId)
                        }
                    }
                }
                movieAdapter.notifyDataSetChanged()
                binding.progressBar.visibility = View.GONE
            }

            override fun onCancelled(error: DatabaseError) {
                // Обработка ошибки
                binding.progressBar.visibility = View.GONE
            }
        })
    }
}
