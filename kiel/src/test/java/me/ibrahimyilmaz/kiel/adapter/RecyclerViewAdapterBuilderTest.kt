package me.ibrahimyilmaz.kiel.adapter

import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import com.google.common.truth.Truth.assertThat
import me.ibrahimyilmaz.kiel.core.AdapterBuilder
import me.ibrahimyilmaz.kiel.core.AdapterFactory
import me.ibrahimyilmaz.kiel.core.RecyclerViewHolder
import me.ibrahimyilmaz.kiel.core.RecyclerViewHolderManager
import me.ibrahimyilmaz.kiel.pageradapter.RecyclerViewPagingDataAdapter
import me.ibrahimyilmaz.kiel.pageradapter.RecyclerViewPagingDataAdapterFactory
import me.ibrahimyilmaz.kiel.utils.TestRecyclerViewHolder
import me.ibrahimyilmaz.kiel.utils.TestStringViewHolder
import org.junit.Before
import org.junit.Test

class RecyclerViewAdapterBuilderTest {

    private lateinit var adapterBuilder: AdapterBuilder<Any>

    @Before
    fun setUp() {
        adapterBuilder = AdapterBuilder()
    }

    @Test
    fun `Should build an instance of RecyclerViewAdapter`() {
        // GIVEN
        adapterBuilder.register(
            viewHolder = ::TestRecyclerViewHolder,
            layoutResource = 1
        )

        // WHEN
        val adapter = adapterBuilder.build(RecyclerViewAdapterFactory())

        // THEN
        assertThat(adapter).isInstanceOf(RecyclerViewAdapter::class.java)
    }

    @Test
    fun `Should build an instance of RecyclerViewPagingDataAdapter`() {
        // GIVEN
        adapterBuilder.register(
            viewHolder = ::TestRecyclerViewHolder,
            layoutResource = 1
        )

        // WHEN
        val adapter = adapterBuilder.build(RecyclerViewPagingDataAdapterFactory())

        // THEN
        assertThat(adapter).isInstanceOf(RecyclerViewPagingDataAdapter::class.java)
    }

    @Test
    fun `Should resolve view type by condition for same item type`() {
        // GIVEN
        var capturedManager:
            RecyclerViewHolderManager<Any, RecyclerViewHolder<Any>>? = null
        val capturingFactory =
            object : AdapterFactory<Any, ListAdapter<Any, RecyclerViewHolder<Any>>> {
                override fun create(
                    recyclerViewHolderManager:
                        RecyclerViewHolderManager<Any, RecyclerViewHolder<Any>>,
                    itemDiffUtil: DiffUtil.ItemCallback<Any>?
                ): ListAdapter<Any, RecyclerViewHolder<Any>> {
                    capturedManager = recyclerViewHolderManager
                    return RecyclerViewAdapterFactory<Any>()
                        .create(recyclerViewHolderManager, itemDiffUtil)
                }
            }
        adapterBuilder.register(
            viewHolder = ::TestRecyclerViewHolder,
            layoutResource = 1,
            condition = { position, _ -> position % 2 == 1 }
        )
        adapterBuilder.register(
            viewHolder = ::TestRecyclerViewHolder,
            layoutResource = 2,
            condition = { position, _ -> position % 2 == 0 }
        )

        // WHEN
        adapterBuilder.build(capturingFactory)

        // THEN
        val manager = capturedManager
        assertThat(manager).isNotNull()
        assertThat(manager!!.getItemViewType(1, Any())).isEqualTo(1)
        assertThat(manager.getItemViewType(3, Any())).isEqualTo(1)
        assertThat(manager.getItemViewType(0, Any())).isEqualTo(2)
        assertThat(manager.getItemViewType(2, Any())).isEqualTo(2)
    }

    @Test
    fun `Should resolve item condition and unconditional fallback`() {
        // GIVEN
        var capturedManager:
            RecyclerViewHolderManager<String, RecyclerViewHolder<String>>? = null
        val capturingFactory =
            object : AdapterFactory<String, ListAdapter<String, RecyclerViewHolder<String>>> {
                override fun create(
                    recyclerViewHolderManager:
                        RecyclerViewHolderManager<String, RecyclerViewHolder<String>>,
                    itemDiffUtil: DiffUtil.ItemCallback<String>?
                ): ListAdapter<String, RecyclerViewHolder<String>> {
                    capturedManager = recyclerViewHolderManager
                    return RecyclerViewAdapterFactory<String>()
                        .create(recyclerViewHolderManager, itemDiffUtil)
                }
            }
        val stringAdapterBuilder = AdapterBuilder<String>()
        stringAdapterBuilder.register(
            viewHolder = ::TestStringViewHolder,
            layoutResource = 1,
            condition = { _, item -> item.startsWith("h") }
        )
        stringAdapterBuilder.register(
            viewHolder = ::TestStringViewHolder,
            layoutResource = 2
        )

        // WHEN
        stringAdapterBuilder.build(capturingFactory)

        // THEN
        val manager = capturedManager
        assertThat(manager).isNotNull()
        assertThat(manager!!.getItemViewType(0, "head")).isEqualTo(1)
        assertThat(manager.getItemViewType(0, "sub")).isEqualTo(2)
        assertThat(manager.getItemViewType("sub")).isEqualTo(2)
    }
}