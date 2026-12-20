![build](https://github.com/ibrahimyilmaz/kiel/workflows/build/badge.svg)
[![Maven Central](https://maven-badges.herokuapp.com/maven-central/io.github.ibrahimyilmaz/kiel/badge.svg?style=plastic)](https://maven-badges.herokuapp.com/maven-central/io.github.ibrahimyilmaz/kiel)
[![Android Arsenal](https://img.shields.io/badge/Android%20Arsenal-Kiel-brightgreen.svg?style=flat)](https://android-arsenal.com/details/1/8140)
[![GitHub license](https://img.shields.io/github/license/ibrahimyilmaz/kiel)](https://github.com/ibrahimyilmaz/kiel/blob/develop/LICENSE)
[![GitHub issues](https://img.shields.io/github/issues/ibrahimyilmaz/kiel)](https://github.com/ibrahimyilmaz/kiel/issues)
[![GitHub stars](https://img.shields.io/github/stars/ibrahimyilmaz/kiel)](https://github.com/ibrahimyilmaz/kiel/stargazers)
## Kiel

Kiel is a `RecyclerView.Adapter` with a minimalistic and convenient Kotlin DSL which provides utility on top of Android's normal `RecyclerView.Adapter`.

<img alt="kiel_icon" src="art/kiel_icon.svg" width="250">

Most of the time:
- We found ourselves repeating same boilerplate code for `RecyclerView.Adapter`.
- We have difficulty in handling `RecyclerView.Adapter` when there are many `viewTypes`.

But now, Kiel may help us to get rid of these problems. You may read the detailed story in
[this](https://medium.com/swlh/build-better-and-clean-recyclerview-adapter-with-kiel-a129882c1e1) blog post.

## Usage:

#### Basic Usage:

##### adapterOf
```kt
 val recyclerViewAdapter = adapterOf<Text> {
                register(
                    layoutResource = R.layout.adapter_message_text_item,
                    viewHolder = ::TextMessageViewHolder,
                    onViewHolderCreated = { vh->
                       //you may handle your on click listener
                       vh.itemView.setOnClickListener {

                       }
                    },
                    onBindViewHolder = { vh, _, it ->
                        vh.messageText.text = it.text
                        vh.sentAt.text = it.sentAt
                    }
                )
     }

 recyclerView.adapter = recyclerViewAdapter
 ```

##### pagingDataAdapterOf
```kt
 val pagingDataAdapterOf = pagingDataAdapterOf<Text> {
                register(
                    layoutResource = R.layout.adapter_message_text_item,
                    viewHolder = ::TextMessageViewHolder,
                    onViewHolderCreated = { vh->
                       //you may handle your on click listener
                       vh.itemView.setOnClickListener {

                       }
                    },
                    onBindViewHolder = { vh, _, it ->
                        vh.messageText.text = it.text
                        vh.sentAt.text = it.sentAt
                    }
                )
     }

 recyclerView.adapter = recyclerViewAdapter
 ```


#### Different View Types:

You may register different `ViewHolder`s to your adapters.

```kt
              register(
                    layoutResource = R.layout.adapter_message_text_item,
                    viewHolder = ::TextMessageViewHolder,
                    onBindViewHolder = { vh, _, it ->
                        vh.messageText.text = it.text
                        vh.sentAt.text = it.sentAt
                    }
                )

                register(
                    layoutResource = R.layout.adapter_message_image_item,
                    viewHolder = ::ImageMessageViewHolder,
                    onBindViewHolder = { vh, _, item ->
                        vh.messageText.text = item.text
                        vh.sentAt.text = item.sentAt

                        Glide.with(vh.messageImage)
                            .load(item.imageUrl)
                            .into(vh.messageImage)
                    }
                )
```
#### View Types with Conditions:

Sometimes the same item type needs different layouts depending on its position or on the item itself. Pass a `condition` to `register` to select the view type. The condition receives the position and the item, and it is evaluated from `getItemViewType(position)`.

For example, a `Head` layout on odd positions and a `Sub` layout on even positions for the same item type:

```kt
val recyclerViewAdapter = adapterOf<Message> {
                register(
                    layoutResource = R.layout.adapter_message_head_item,
                    viewHolder = ::HeadMessageViewHolder,
                    condition = { position, _ -> position % 2 == 1 },
                    onBindViewHolder = { vh, _, it ->
                        vh.messageText.text = it.text
                    }
                )

                register(
                    layoutResource = R.layout.adapter_message_sub_item,
                    viewHolder = ::SubMessageViewHolder,
                    condition = { position, _ -> position % 2 == 0 },
                    onBindViewHolder = { vh, _, it ->
                        vh.messageText.text = it.text
                    }
                )
     }

recyclerView.adapter = recyclerViewAdapter
```

The condition can also inspect the item, for example `condition = { _, item -> item.isHead }`.

Conditions registered for the same item type are evaluated in registration order and the first match wins. A registration without a condition matches any position, so place it last when you use it as a fallback. If no condition matches an item at a position, Kiel throws an error instead of guessing a view type. Each conditional registration needs its own layout resource, because Kiel uses the layout resource as the view type. The `onBindViewHolder` (and payload) listener of the matched registration is the one that runs, so each layout can bind the same item type in its own way.

The same `condition` argument works with `pagingDataAdapterOf`.

#### Handling Events:

As `ViewHolder` instance is accessible in:
- `onViewHolderCreated`
- `onBindViewHolder`
- `onBindViewHolderWithPayload`


You can handle the events in the same way how you did it before.
```kt
 val recyclerViewAdapter = adapterOf<Text> {
                register(
                    layoutResource = R.layout.adapter_message_text_it,
                    viewHolder = ::TextMessageViewHolder,
                    onViewHolderCreated = { vh->
                       vh.itemView.setOnClickListener {

                       }
                       vh.messageText.addTextChangedListener{text ->

                       }
                    },
                    onBindViewHolder = { vh, _, it ->
                        vh.messageText.text = it.text
                        vh.sentAt.text = it.sentAt
                    }
                )
 }

recyclerView.adapter = recyclerViewAdapter
```
#### View Binding:

As `ViewHolder` instance is accessible in:
- `onViewHolderCreated`
- `onBindViewHolder`
- `onBindViewHolderWithPayload`

You may define your ViewBinding in your ViewHolder class and you can easily reach it:

```kt

class TextMessageViewHolder(view: View) : RecyclerViewHolder<Text>(view) {
    val binding = AdapterTextItemBinding.bind(view)
}

val recyclerViewAdapter = adapterOf<Text> {
                register(
                    layoutResource = R.layout.adapter_message_text_it,
                    viewHolder = ::TextMessageViewHolder,
                    onViewHolderCreated = { vh->
                       vh.binding.
                    },
                    onBindViewHolder = { vh, _, it ->
                       vh.binding.messageText.text = it.text
                       vh.binding.sentAt.text = it.sentAt
                    }
                )
 }
```

#### DiffUtil:

```kt
val recyclerViewAdapter = adapterOf<MessageViewState> {
                diff(
                    areContentsTheSame = { old, new -> old == new },
                    areItemsTheSame = { old, new -> old.message.id == new.message.id },
                    getChangePayload = { oldItem, newItem ->
                        val diffBundle = Bundle()

                        if (oldItem.selectionState != newItem.selectionState) {
                            diffBundle.putParcelable(
                                TextMessageViewHolder.KEY_SELECTION,
                                newItem.selectionState
                            )
                        }

                        if (diffBundle.isEmpty) null else diffBundle
                    }
                )
                register (
                    layoutResource = R.layout.adapter_message_text_item,
                    viewHolder = ::TextMessageViewHolder,
                    onBindViewHolder = { vh, _, it ->
                        vh.messageText.text = it.message.text
                        vh.sentAt.text = it.message.sentAt
                    }
                )

```
Download
--------

```groovy
implementation 'io.github.ibrahimyilmaz:kiel:latestVersion'
```

latestVersion = `1.2.1`

License
-------
```
Copyright 2020 Ibrahim Yilmaz

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

   http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
