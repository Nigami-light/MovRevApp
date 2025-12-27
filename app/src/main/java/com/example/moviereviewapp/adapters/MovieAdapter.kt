package com.example.moviereviewapp.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.moviereviewapp.databinding.ItemMovieBinding
import com.example.moviereviewapp.models.Movie

class MovieAdapter(
    private val movies: List<Movie>,
    private val clickListener: (Movie) -> Unit
) : RecyclerView.Adapter<MovieAdapter.MovieViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MovieViewHolder {
        val binding = ItemMovieBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MovieViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MovieViewHolder, position: Int) {
        holder.bind(movies[position], clickListener)
    }

    override fun getItemCount(): Int = movies.size

    class MovieViewHolder(private val binding: ItemMovieBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(movie: Movie, clickListener: (Movie) -> Unit) {
            binding.tvMovieTitle.text = movie.title
            binding.tvMovieGenre.text = "Жанр: ${movie.genre}"
            binding.tvMovieRating.text = String.format("%.1f", movie.averageRating)
            binding.root.setOnClickListener { clickListener(movie) }
        }
    }
}
