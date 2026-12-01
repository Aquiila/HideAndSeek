# Match diagrams

The first version, in three parts: who writes the shared match, how a phone works out the phase, and how the objects behind the map fit together. The shared match is a data flow diagram, drawn in two levels. It shows where data moves, not the order of taps and not the screen.

## Who writes the match (data-flow diagram)

Two phones share one match. The host creates it and taps "We hide" or "We seek." The joining phone takes the other job, so the host can be the hider or the seeker.

The picture uses four boxes because those are roles, not four phones. The host phone is also the hider or the seeker. The joining phone is the other one.

A rectangle is a role, outside the match. A rounded rectangle is a process: data comes in and data goes out. An arrow is one kind of data. The cylinder is the match record, where that data is kept. A store is usually drawn as two horizontal lines. This picture uses a cylinder because that is the store shape available here. A phone never connects straight to the store, and the store never connects straight to a phone. A process sits between them. Data that never moves is left off the picture.

### The whole match

The match is one process. The arrows in are the writes. The arrows out are the same match record, read back by each role. That is still the two phones.

```mermaid
flowchart TB
  host["Host phone"]
  joiner["Joining phone"]
  seeker["Seeker phone"]
  hider["Hider phone"]
  shared("Shared match")

  host -->|"code"| shared
  host -->|"host id"| shared
  host -->|"hider id"| shared
  host -->|"hiding start"| shared
  host -->|"duration"| shared
  host -->|"zone radius"| shared
  host -->|"area id"| shared
  joiner -->|"seeker id"| shared
  seeker -->|"seeker location"| shared
  seeker -->|"pending question"| shared
  hider -->|"sent answer"| shared
  hider -->|"found time"| shared
  shared -->|"match record"| host
  shared -->|"match record"| joiner
  shared -->|"match record"| seeker
  shared -->|"match record"| hider
```

### The separate writes

The one process splits into a process for each write. Those processes put the data in the match record.

```mermaid
flowchart TB
  host["Host phone"]
  joiner["Joining phone"]
  seeker["Seeker phone"]
  hider["Hider phone"]

  create("Create match")
  start("Start hiding")
  join("Join")
  publish("Publish location")
  ask("Ask")
  send("Send")
  found("Found")
  read("Read match")
  record[("Match record")]

  host -->|"code"| create
  host -->|"host id"| create
  create -->|"code"| record
  create -->|"host id"| record

  host -->|"hider id"| start
  host -->|"hiding start"| start
  host -->|"duration"| start
  host -->|"zone radius"| start
  host -->|"area id"| start
  start -->|"hider id"| record
  start -->|"hiding start"| record
  start -->|"duration"| record
  start -->|"zone radius"| record
  start -->|"area id"| record

  joiner -->|"seeker id"| join
  join -->|"seeker id"| record

  seeker -->|"seeker location"| publish
  publish -->|"seeker location"| record

  seeker -->|"pending question"| ask
  ask -->|"pending question"| record

  hider -->|"sent answer"| send
  send -->|"sent answer"| record

  hider -->|"found time"| found
  found -->|"found time"| record

  record -->|"match record"| read
  read -->|"match record"| host
  read -->|"match record"| joiner
  read -->|"match record"| seeker
  read -->|"match record"| hider
```

The host writes the code and the host id when the match is created. When hiding starts, the host writes the hider id, the hiding start, the duration, the zone radius, and the area id. The hider id can be either phone. The host already chose that with "We hide" or "We seek."

The joining phone writes the seeker id once. That write shows the second phone is in. It does not mean the joining phone is the seeker. The seeker phone writes the seeker location, and the pending question. The hider phone writes each sent answer on Send, and the found time on Found.

The pending question is the question that was asked. Yes or no is written only in a sent answer. The hider location, the chosen station, and endgame stay on the hider phone, so they have no arrow.

## How the phase is worked out (decision flowchart)

An oval is the start or the stop. A parallelogram is data coming in, or the phase coming out. A rectangle is a calculation. A diamond is a question, and its two arrows are yes and no. The arrows are the order of the steps, not data moving between phones.

```mermaid
flowchart TD
  start([Start])
  read[/Read the match and the server clock/]
  seekerCheck{"Has a seeker joined?"}
  waiting[/Waiting/]
  foundCheck{"Is found time set?"}
  over[/Over/]
  startedCheck{"Has hiding started?"}
  ready[/Ready/]
  endTime["Hiding end is hiding start plus the duration"]
  timeCheck{"Is the server time before hiding end?"}
  hiding[/Hiding/]
  seeking[/Seeking/]
  stop([Stop])

  start --> read
  read --> seekerCheck
  seekerCheck -->|no| waiting
  seekerCheck -->|yes| foundCheck
  foundCheck -->|yes| over
  foundCheck -->|no| startedCheck
  startedCheck -->|no| ready
  startedCheck -->|yes| endTime
  endTime --> timeCheck
  timeCheck -->|yes| hiding
  timeCheck -->|no| seeking
  waiting --> stop
  over --> stop
  ready --> stop
  hiding --> stop
  seeking --> stop
```

The phase is a calculation. No phone writes it. The phone asks the questions from top to bottom and keeps the first phase that fits. Hiding end is hiding start plus the duration. Waiting means no seeker yet. Over means found time is set. The flowchart asks that before it asks whether hiding has started, so a found match does not go back to hiding. Ready means hiding has not started. Hiding means the server time is still before that end. Seeking means that end has passed and found time is still empty. A round that finishes goes through waiting, ready, hiding, seeking, and then over.

## How the objects relate (object diagram)

This is one moment, just after hiding starts. A rectangle is one real object. The top line is its own name, then the kind of thing it is. The lines under that are its values at this moment. A solid line is a link. The filled diamond means the file inside the app is made of the city, the area, and the stations. A dashed arrow means that phone reads that file. The game size has no line to the match, because the size stands on its own. The match links to the playable area, not to the city. The hider phone has no line to the match.

```mermaid
classDiagram
  direction TB

  class places["place list : file inside the app"]
  class vancouver["vancouver : City"] {
    id = vancouver
    name = Vancouver
  }
  class waterfront["waterfront : Station"] {
    id = waterfront
    name = Waterfront
    latitude = 49.285929
    longitude = -123.111532
    mode = Metro
    cityId = vancouver
  }
  class kingEdward["kingEdward : Station"] {
    id = king-edward
    name = King Edward
    latitude = 49.249175
    longitude = -123.115450
    mode = Metro
    cityId = vancouver
  }
  class marineDrive["marineDrive : Station"] {
    id = marine-drive
    name = Marine Drive
    latitude = 49.209779
    longitude = -123.117058
    mode = Metro
    cityId = vancouver
  }
  class joyce["joyce : Station"] {
    id = joyce-collingwood
    name = Joyce-Collingwood
    latitude = 49.238399
    longitude = -123.031791
    mode = Metro
    cityId = vancouver
  }
  class area["vancouverArea : PlayableArea"] {
    id = vancouver-area-001
    name = Vancouver_Area_001
    border = closed ring
    stationIds = waterfront, king-edward, marine-drive, joyce-collingwood
  }
  class medium["medium : GameSize"] {
    hidingMinutes = 60
    zoneRadiusMeters = 500
  }
  class match["thisMatch : Match"] {
    areaId = vancouver-area-001
    duration = 60 minutes
    zoneRadius = 500 meters
  }
  class hiderPhone["hiderPhone : Phone"] {
    location = kept on this phone
    chosenStation = none yet
  }
  class seekerPhone["seekerPhone : Phone"]

  places *-- vancouver
  places *-- area
  places *-- waterfront
  places *-- kingEdward
  places *-- marineDrive
  places *-- joyce
  area --> waterfront : station id
  area --> kingEdward : station id
  area --> marineDrive : station id
  area --> joyce : station id
  waterfront --> vancouver : city id
  kingEdward --> vancouver : city id
  marineDrive --> vancouver : city id
  joyce --> vancouver : city id
  match --> area : area id
  hiderPhone ..> places : reads
  seekerPhone ..> places : reads
```

A city is an id and a name. A station has coordinates, a mode, and the id of its city. The playable area has a closed border and the ids of the stations still in the game. A closed border is a loop of points that returns to the start.

The area this version ships is Vancouver_Area_001. Later, the host will set the area up. This version hardcodes it in the file inside the app. That file is the place list that ships with the app. It already holds Vancouver, the four stations, and that area. The players do not write it, and the match does not hold the border. Both phones read the border and the stations from that list.

The match stores the area id, so both phones know which area in the list they are playing. It also stores the duration and the zone radius. The game size stands on its own. Medium, the size this version uses, is 60 minutes and 500 meters. The hider location stays on the hider phone. The chosen station stays there too. At this moment it is still empty, because the phone picks the station when hiding ends.
